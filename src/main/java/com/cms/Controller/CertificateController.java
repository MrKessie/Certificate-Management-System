package com.cms.Controller;

import com.cms.Enum.CertificateStatus;
import com.cms.Repository.StudentRepository;
import com.cms.Service.CertificateFileCleaner;
import com.cms.Model.*;
import com.cms.Service.*;
import com.cms.VerificationResults;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/certificate")
public class CertificateController {

    @Autowired
    CertificateFileCleaner certificateFileCleaner;

    @Autowired
    private CertificateService certificateService;

    @Autowired
    StudentService studentService;

    @Autowired
    CertificateVerifyService certificateVerifyService;

    @Autowired
    ProgrammeService programmeService;

    @Autowired
    DepartmentService departmentService;

    @Autowired
    AcademicYearService academicYearService;

    @Autowired
    UserService userService;

    @Autowired
    UserActivityService userActivityService;

    @Autowired
    FileStorageService fileStorageService;

    @Autowired
    CertificateStatusService certificateStatusService;

    @Autowired
    CertificateStampService certificateStampService;

    @Autowired
    QrCodeService qrCodeService;

    @Autowired
    PublicLinks publicLinks;

    @Autowired
    BulkCertificateUploadService bulkCertificateUploadService;

    @Autowired
    StudentProfileService studentProfileService;

    @Autowired
    StudentRepository studentRepository;







    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        return userService.findById(Integer.parseInt(username));
    }


    //========== METHOD TO UPLOAD A CERTIFICATE ==========
    @PostMapping("/add")
    public ResponseEntity<Map<String, String>> uploadCertificate(@RequestParam int certificateId, @RequestParam("studentId") int studentId,
                                                                 @RequestParam String studentName, @RequestParam Programme programme,
                                                                 @RequestParam AcademicYear academicYear, @RequestParam Department department,
                                                                 @RequestParam String graduateClass, @RequestParam("certificateFile") MultipartFile certificateFile) throws IOException {

        User currentUser = getCurrentUser();
        Map<String, String> response = new HashMap<>();

        // Check if certificate with the given ID already exists
        if (certificateService.existsByCertificateId(certificateId)) {
            response.put("status", "error");
            response.put("message", "Certificate already exists.");
            userActivityService.logActivity(currentUser, "ADD_CERTIFICATE_FAILED",
                    "Attempted to add existing certificate: " + certificateId);
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        Student student = studentService.findByStudentId(studentId);
        if (student == null) {
            response.put("status", "error");
            response.put("message", "Student does not exist.");
            userActivityService.logActivity(currentUser, "ADD_CERTIFICATE_FAILED",
                    "Attempted to add existing certificate: " + certificateId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        // Save the file under a generated name in the configured storage folder
        String relativePath;
        try {
            relativePath = fileStorageService.storeCertificate(certificateFile);
        } catch (IllegalArgumentException e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
            userActivityService.logActivity(currentUser, "ADD_CERTIFICATE_FAILED",
                    "Rejected certificate file for certificate: " + certificateId);
            return ResponseEntity.badRequest().body(response);
        }

        // Save certificate record to database
        Certificate certificate = new Certificate();
        certificate.setCertificateId(certificateId);
        certificate.setCertificatePath(relativePath);
        certificate.setStudentId(student);
        certificate.setStudentName(studentName);
        certificate.setProgramme(programme);
        certificate.setDepartment(department);
        certificate.setAcademicYear(academicYear);
        certificate.setGraduateClass(graduateClass);

        Certificate savedCertificate = certificateService.addCertificate(certificate);

        if (savedCertificate == null) {
            response.put("status", "error");
            response.put("message", "Failed to add certificate. It may already exist.");
            userActivityService.logActivity(currentUser, "ADD_CERTIFICATE_FAILED",
                    "Attempted to add existing certificate: " + certificateId);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }

        response.put("status", "success");
        response.put("message", "Certificate added successfully!");
        userActivityService.logActivity(currentUser, "ADD_CERTIFICATE_SUCCESS",
                "Attempted to add existing certificate: " + certificateId);
        return ResponseEntity.ok(response);
    }



    //========== METHOD TO IMPORT CERTIFICATE FROM AN EXCEL FILE
    @PostMapping("/import")
    public ResponseEntity<List<Map<String, Object>>> importCertificates(@RequestParam("file") MultipartFile file) {
        User currentUser = getCurrentUser();
        try {
            List<Map<String, Object>> results = certificateService.importCertificates(file);
            return ResponseEntity.ok(results);
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }


    //========== METHOD TO VERIFY A CERTIFICATE IN BULK ==========
    @GetMapping("/verify/bulk")
    public ResponseEntity<?> bulkVerify(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("File is empty.");
        }

        try {
            List<Integer> studentIds = certificateService.parseExcelFile(file);
            List<VerificationResults> results = certificateService.bulkVerify(studentIds);
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing file.");
        }
    }



    @GetMapping("/all")
    @ResponseBody
    public List<Certificate> facultyList() {
        return certificateService.allCertificateLis();
    }


    //========== METHOD TO VIEW A CERTIFICATE PDF (logged-in users only) ==========
    @GetMapping("/file/{certificateId}")
    public ResponseEntity<Resource> viewCertificateFile(@PathVariable int certificateId) {
        Optional<Path> file = certificateService.findById(certificateId)
                .flatMap(certificate -> fileStorageService.resolveCertificate(certificate.getCertificatePath()));

        if (file.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"certificate-" + certificateId + ".pdf\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(file.get()));
    }



    //========== PRINT COPY: the PDF with a verification QR code and code in the corner ==========
    @GetMapping("/print/{certificateId}")
    public ResponseEntity<byte[]> printCopy(@PathVariable int certificateId) throws IOException {
        Optional<Certificate> certificate = certificateService.findById(certificateId);
        Optional<Path> file = certificate.flatMap(c -> fileStorageService.resolveCertificate(c.getCertificatePath()));
        if (file.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        byte[] pdf = certificateStampService.stamp(file.get(), certificate.get());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"certificate-" + certificateId + "-print.pdf\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(pdf);
    }

    //========== QR CODE that opens the public verification page ==========
    @GetMapping("/qr/{certificateId}")
    public ResponseEntity<byte[]> qrCode(@PathVariable int certificateId) {
        return certificateService.findById(certificateId)
                .map(c -> ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"certificate-" + certificateId + "-qr.png\"")
                        .body(qrCodeService.png(publicLinks.verifyPage(c.getVerificationCode()), 360)))
                .orElse(ResponseEntity.notFound().build());
    }

    //========== STATUS: requested, printed, signed, ready for collection, collected ==========
    @PostMapping("/status/{certificateId}")
    public ResponseEntity<Map<String, Object>> changeStatus(@PathVariable int certificateId, @RequestParam CertificateStatus status,
                                                            @RequestParam(required = false) String note) {
        Optional<Certificate> certificate = certificateService.findById(certificateId);
        if (certificate.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Certificate not found."));
        }
        User currentUser = getCurrentUser();
        boolean changed = certificateStatusService.changeStatus(certificate.get(), status, currentUser, note);
        if (!changed) {
            return ResponseEntity.ok(Map.of("changed", false, "message", "The certificate already has that status."));
        }
        userActivityService.logActivity(currentUser, "CHANGE_CERTIFICATE_STATUS",
                "Certificate " + certificateId + " is now " + status.getLabel());
        String message = "Status changed to " + status.getLabel() + "."
                + (status == CertificateStatus.READY ? " The student is being told by email and SMS where possible." : "");
        return ResponseEntity.ok(Map.of("changed", true, "message", message));
    }

    //========== MANY CERTIFICATES AT ONCE: a zip of PDFs named by student ID ==========
    @PostMapping("/bulk-upload")
    public ResponseEntity<?> bulkUpload(@RequestParam("file") MultipartFile file,
                                        @RequestParam(defaultValue = "false") boolean replaceExisting) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No file was uploaded."));
        }
        try {
            return ResponseEntity.ok(bulkCertificateUploadService.upload(file.getInputStream(), replaceExisting, getCurrentUser()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not read the zip file."));
        }
    }

    //========== STUDENT PROFILE: everything about one student ==========
    @GetMapping("/student-profile/{studentId}")
    public ResponseEntity<Map<String, Object>> studentProfile(@PathVariable int studentId) {
        return studentProfileService.profile(studentId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "No student with ID " + studentId + ".")));
    }

    @PostMapping("/student-contact/{studentId}")
    public ResponseEntity<Map<String, String>> updateStudentContact(@PathVariable int studentId,
                                                                    @RequestParam(required = false) String email,
                                                                    @RequestParam(required = false) String phone) {
        Student student = studentRepository.findByStudentId(studentId);
        if (student == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Student not found."));
        }
        String cleanEmail = email == null ? "" : email.trim();
        String cleanPhone = phone == null ? "" : phone.trim();
        if (!cleanEmail.isEmpty() && (cleanEmail.length() > 120 || !cleanEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please enter a valid email address."));
        }
        if (!cleanPhone.isEmpty() && (cleanPhone.length() > 30 || SmsService.cleanNumber(cleanPhone) == null)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please enter a valid phone number."));
        }
        student.setEmail(cleanEmail.isEmpty() ? null : cleanEmail);
        student.setPhone(cleanPhone.isEmpty() ? null : cleanPhone);
        studentRepository.save(student);
        userActivityService.logActivity(getCurrentUser(), "UPDATE_STUDENT_CONTACT", "Updated contact details of student " + studentId);
        return ResponseEntity.ok(Map.of("message", "Contact details saved."));
    }

    //============= METHOD TO DELETE CERTIFICATE BY CERTIFICATE ID =============//
    @DeleteMapping("/delete/{certificateId}")
    public ResponseEntity<String> deleteCertificate(@PathVariable int certificateId) {
        User currentUser = getCurrentUser();
        if (certificateService.existsByCertificateId(certificateId)) {
            certificateFileCleaner.deleteAndCleanUp(() -> certificateService.deleteCertificate(certificateId));
            userActivityService.logActivity(currentUser, "DELETE_CERTIFICATE_SUCCESS",
                    "Deleted certificate with ID: " + certificateId);
            return ResponseEntity.ok("Certificate deleted successfully!");
        } else {
            userActivityService.logActivity(currentUser, "DELETE_CERTIFICATE_FAILED",
                    "Attempted to delete non-existent certificate ID: " + certificateId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Certificate not found.");
        }
    }



}
