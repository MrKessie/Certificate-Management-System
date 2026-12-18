package com.cms.Service;

import com.cms.Model.Certificate;
import com.cms.Model.Student;
import com.cms.Model.User;
import com.cms.PDFExtractors;
import com.cms.Repository.CertificateRepository;
import com.cms.Repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;

/**
 * Adds many certificates from one zip of PDFs. Each PDF is matched to a student by the number at the
 * start of its file name ("9040011234.pdf", "9040011234 - Ama Mensah.pdf"). The new certificate takes its
 * programme, department and academic year from the student, and its class from the PDF text where it can.
 */
@Service
public class BulkCertificateUploadService {

    private static final int MAX_FILES = 1000;
    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 1024L * 1024 * 1024;
    private static final Pattern STUDENT_ID = Pattern.compile("^(\\d{1,10})(?!\\d)");
    private static final Pattern CLASS = Pattern.compile(
            "with\\s+((?:FIRST|SECOND|THIRD)\\s+CLASS\\s+HONOURS(?:\\s*\\([^)]+\\))?|PASS)\\b", Pattern.CASE_INSENSITIVE);

    private final StudentRepository studentRepository;
    private final CertificateRepository certificateRepository;
    private final FileStorageService fileStorageService;
    private final CertificateFileCleaner certificateFileCleaner;
    private final UserActivityService userActivityService;

    public BulkCertificateUploadService(StudentRepository studentRepository, CertificateRepository certificateRepository,
                                        FileStorageService fileStorageService, CertificateFileCleaner certificateFileCleaner,
                                        UserActivityService userActivityService) {
        this.studentRepository = studentRepository;
        this.certificateRepository = certificateRepository;
        this.fileStorageService = fileStorageService;
        this.certificateFileCleaner = certificateFileCleaner;
        this.userActivityService = userActivityService;
    }

    /**
     * @param replaceExisting when true, a student who already has a certificate gets its PDF replaced;
     *                        when false, that file is skipped
     * @return one result per PDF in the zip
     * @throws IllegalArgumentException if the upload is not a readable zip
     */
    public List<Map<String, Object>> upload(InputStream zip, boolean replaceExisting, User by) throws IOException {
        List<Map<String, Object>> results = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        long total = 0;
        int files = 0;
        try (ZipInputStream in = new ZipInputStream(zip)) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                String name = baseName(entry.getName());
                if (entry.isDirectory() || name.startsWith(".") || entry.getName().startsWith("__MACOSX/")) {
                    continue;
                }
                if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
                    results.add(result(name, null, "skipped", "Not a PDF file."));
                    continue;
                }
                if (++files > MAX_FILES) {
                    results.add(result(name, null, "error", "Only the first " + MAX_FILES + " PDFs in a zip are read."));
                    break;
                }
                byte[] bytes;
                try {
                    bytes = readLimited(in, MAX_FILE_BYTES);
                } catch (IllegalArgumentException e) {
                    results.add(result(name, null, "error", e.getMessage()));
                    continue;
                }
                total += bytes.length;
                if (total > MAX_TOTAL_BYTES) {
                    results.add(result(name, null, "error", "The zip holds more than 1 GB of PDFs; the rest were not read."));
                    break;
                }
                results.add(handle(name, bytes, replaceExisting, seen, by));
            }
        } catch (ZipException e) {
            throw new IllegalArgumentException("The file is not a valid zip archive.");
        }
        if (files == 0 && results.isEmpty()) {
            throw new IllegalArgumentException("The zip does not contain any PDF files.");
        }
        long added = results.stream().filter(r -> "created".equals(r.get("outcome"))).count();
        long replaced = results.stream().filter(r -> "replaced".equals(r.get("outcome"))).count();
        userActivityService.logActivity(by, "BULK_UPLOAD_CERTIFICATES",
                String.format("Zip upload: %d added, %d replaced, %d not added", added, replaced, results.size() - added - replaced));
        return results;
    }

    private Map<String, Object> handle(String name, byte[] pdf, boolean replaceExisting, Set<Integer> seen, User by) {
        Matcher m = STUDENT_ID.matcher(name);
        if (!m.find()) {
            return result(name, null, "error", "The file name must start with the student ID.");
        }
        int studentId = Integer.parseInt(m.group(1));
        if (!seen.add(studentId)) {
            return result(name, studentId, "error", "Another PDF in this zip is already for this student.");
        }
        Student student = studentRepository.findByStudentId(studentId);
        if (student == null) {
            return result(name, studentId, "error", "No student with this ID.");
        }
        List<Certificate> existing = certificateRepository.findByStudentIdOrderByDateAddedDesc(student);
        if (!existing.isEmpty() && !replaceExisting) {
            return result(name, studentId, "skipped", "The student already has a certificate.");
        }
        try {
            String path = fileStorageService.storeCertificate(pdf);
            if (!existing.isEmpty()) {
                Certificate certificate = existing.get(0);
                certificateFileCleaner.deleteAndCleanUp(() -> {
                    certificate.setCertificatePath(path);
                    certificateRepository.save(certificate);
                    return true;
                });
                return result(name, studentId, "replaced",
                        "Replaced the PDF of certificate " + certificate.getCertificateId() + ".");
            }
            Certificate certificate = new Certificate();
            certificate.setCertificateId(certificateRepository.findMaxCertificateId() + 1);
            certificate.setStudentId(student);
            certificate.setStudentName(student.getStudentName());
            certificate.setProgramme(student.getProgramme());
            certificate.setDepartment(student.getDepartment());
            certificate.setAcademicYear(student.getAcademicYear());
            certificate.setGraduateClass(readClass(pdf));
            certificate.setCertificatePath(path);
            try {
                certificateRepository.save(certificate);
            } catch (RuntimeException e) {
                fileStorageService.deleteCertificateFile(path);
                throw e;
            }
            Map<String, Object> r = result(name, studentId, "created",
                    "Added certificate " + certificate.getCertificateId()
                            + (certificate.getGraduateClass() == null ? " (class not found in the PDF: please fill it in)." : "."));
            r.put("certificateId", certificate.getCertificateId());
            return r;
        } catch (IllegalArgumentException e) {
            return result(name, studentId, "error", e.getMessage());
        } catch (IOException | RuntimeException e) {
            return result(name, studentId, "error", "Could not save: " + e.getMessage());
        }
    }

    /** The class of degree printed on the certificate, e.g. "FIRST CLASS HONOURS", or null if not found. */
    static String readClass(byte[] pdf) {
        try {
            String text = PDFExtractors.extractTextFromPDF(new ByteArrayInputStream(pdf)).replaceAll("\\s+", " ");
            Matcher m = CLASS.matcher(text);
            return m.find() ? m.group(1).replaceAll("\\(\\s+", "(").replaceAll("\\s+\\)", ")").trim() : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static byte[] readLimited(InputStream in, long max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[64 * 1024];
        long read = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            read += n;
            if (read > max) {
                throw new IllegalArgumentException("The PDF is larger than 20 MB.");
            }
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    private static String baseName(String path) {
        String p = path.replace('\\', '/');
        return p.substring(p.lastIndexOf('/') + 1);
    }

    private static Map<String, Object> result(String file, Integer studentId, String outcome, String message) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("file", file);
        r.put("studentId", studentId);
        r.put("outcome", outcome);
        r.put("message", message);
        return r;
    }
}
