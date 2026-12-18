package com.cms.Service;

import com.cms.Enum.CertificateStatus;
import com.cms.Model.*;
import com.cms.Repository.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Figures for the statistics page and its Excel export. Monthly counts cover the chosen dates; the status
 * breakdown and pending collections describe today. The tables are small (one row per certificate,
 * collection or check), so the counting is done here rather than in SQL.
 */
@Service
public class ReportService {

    private final CertificateRepository certificateRepository;
    private final CertificateIssueRepository issueRepository;
    private final CertificateVerifyRepository verifyRepository;
    private final OnlineVerificationRepository onlineVerificationRepository;

    public ReportService(CertificateRepository certificateRepository, CertificateIssueRepository issueRepository,
                         CertificateVerifyRepository verifyRepository, OnlineVerificationRepository onlineVerificationRepository) {
        this.certificateRepository = certificateRepository;
        this.issueRepository = issueRepository;
        this.verifyRepository = verifyRepository;
        this.onlineVerificationRepository = onlineVerificationRepository;
    }

    /** Snapshot of everything one report needs, read once. */
    private record Data(LocalDate from, LocalDate to, List<Certificate> certificates, List<CertificateIssue> issues,
                        List<CertificateVerify> verifications, List<OnlineVerification> online) {

        boolean inRange(LocalDateTime t) {
            return t != null && !t.toLocalDate().isBefore(from) && !t.toLocalDate().isAfter(to);
        }
    }

    private Data load(LocalDate from, LocalDate to) {
        return new Data(from, to, certificateRepository.findAll(), issueRepository.findAll(),
                verifyRepository.findAll(), onlineVerificationRepository.findAll());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary(LocalDate from, LocalDate to) {
        Data d = load(from, to);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", from);
        result.put("to", to);
        result.put("monthly", monthly(d));
        result.put("totals", Map.of(
                "certificatesAdded", d.certificates.stream().filter(c -> d.inRange(c.getDateAdded())).count(),
                "issued", d.issues.stream().filter(i -> d.inRange(i.getDateIssued())).count(),
                "staffVerifications", d.verifications.stream().filter(v -> d.inRange(v.getDateVerified())).count(),
                "onlineVerifications", d.online.stream().filter(o -> o.isFound() && d.inRange(o.getCheckedAt())).count(),
                "onlineNotFound", d.online.stream().filter(o -> !o.isFound() && d.inRange(o.getCheckedAt())).count()));
        result.put("statusCounts", statusCounts(d));
        result.put("pendingByFaculty", pendingByFaculty(d));
        result.put("topOrganizations", topOrganizations(d, 10));
        return result;
    }

    private List<Map<String, Object>> monthly(Data d) {
        Map<YearMonth, long[]> months = new LinkedHashMap<>();
        for (YearMonth m = YearMonth.from(d.from); !m.isAfter(YearMonth.from(d.to)); m = m.plusMonths(1)) {
            months.put(m, new long[4]);
        }
        Function<LocalDateTime, long[]> slot = t -> d.inRange(t) ? months.get(YearMonth.from(t)) : null;
        d.certificates.forEach(c -> Optional.ofNullable(slot.apply(c.getDateAdded())).ifPresent(a -> a[0]++));
        d.issues.forEach(i -> Optional.ofNullable(slot.apply(i.getDateIssued())).ifPresent(a -> a[1]++));
        d.verifications.forEach(v -> Optional.ofNullable(slot.apply(v.getDateVerified())).ifPresent(a -> a[2]++));
        d.online.stream().filter(OnlineVerification::isFound)
                .forEach(o -> Optional.ofNullable(slot.apply(o.getCheckedAt())).ifPresent(a -> a[3]++));
        List<Map<String, Object>> rows = new ArrayList<>();
        months.forEach((month, counts) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", month.toString());
            row.put("certificatesAdded", counts[0]);
            row.put("issued", counts[1]);
            row.put("staffVerifications", counts[2]);
            row.put("onlineVerifications", counts[3]);
            rows.add(row);
        });
        return rows;
    }

    private List<Map<String, Object>> statusCounts(Data d) {
        Map<CertificateStatus, Long> counts = d.certificates.stream()
                .filter(c -> c.getStatus() != null)
                .collect(Collectors.groupingBy(Certificate::getStatus, () -> new EnumMap<>(CertificateStatus.class), Collectors.counting()));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CertificateStatus status : CertificateStatus.values()) {
            rows.add(Map.of("status", status.name(), "label", status.getLabel(), "count", counts.getOrDefault(status, 0L)));
        }
        return rows;
    }

    private List<Map<String, Object>> pendingByFaculty(Data d) {
        Map<String, Long> counts = new TreeMap<>();
        for (Certificate c : d.certificates) {
            if (c.getStatus() == CertificateStatus.COLLECTED) {
                continue;
            }
            counts.merge(facultyOf(c), 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(e -> Map.<String, Object>of("faculty", e.getKey(), "count", e.getValue()))
                .toList();
    }

    private List<Map<String, Object>> topOrganizations(Data d, int limit) {
        Map<String, String> displayNames = new HashMap<>();
        Map<String, long[]> counts = new HashMap<>();
        Function<String, String> key = name -> name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        for (CertificateVerify v : d.verifications) {
            if (d.inRange(v.getDateVerified()) && v.getOrganization() != null && !v.getOrganization().isBlank()) {
                displayNames.putIfAbsent(key.apply(v.getOrganization()), v.getOrganization().trim());
                counts.computeIfAbsent(key.apply(v.getOrganization()), k -> new long[2])[0]++;
            }
        }
        for (OnlineVerification o : d.online) {
            if (o.isFound() && d.inRange(o.getCheckedAt()) && o.getOrganization() != null && !o.getOrganization().isBlank()) {
                displayNames.putIfAbsent(key.apply(o.getOrganization()), o.getOrganization().trim());
                counts.computeIfAbsent(key.apply(o.getOrganization()), k -> new long[2])[1]++;
            }
        }
        return counts.entrySet().stream()
                .sorted(Comparator.comparingLong((Map.Entry<String, long[]> e) -> e.getValue()[0] + e.getValue()[1]).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(limit)
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("organization", displayNames.get(e.getKey()));
                    row.put("staff", e.getValue()[0]);
                    row.put("online", e.getValue()[1]);
                    row.put("total", e.getValue()[0] + e.getValue()[1]);
                    return row;
                })
                .toList();
    }

    private static String facultyOf(Certificate c) {
        if (c.getDepartment() != null && c.getDepartment().getFaculty() != null) {
            return c.getDepartment().getFaculty().getFacultyName();
        }
        if (c.getStudentId() != null && c.getStudentId().getFaculty() != null) {
            return c.getStudentId().getFaculty().getFacultyName();
        }
        return "Unknown faculty";
    }

    // ---------- Excel export ----------

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public byte[] exportExcel(LocalDate from, LocalDate to) throws IOException {
        Map<String, Object> summary = summary(from, to);
        Data d = load(from, to);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle header = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            header.setFont(bold);
            CellStyle date = wb.createCellStyle();
            date.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("yyyy-mm-dd hh:mm"));

            Sheet monthly = sheet(wb, header, "By month", "Month", "Certificates added", "Collected", "Verified by staff", "Verified online");
            for (Map<String, Object> row : (List<Map<String, Object>>) summary.get("monthly")) {
                addRow(monthly, date, row.get("month"), row.get("certificatesAdded"), row.get("issued"),
                        row.get("staffVerifications"), row.get("onlineVerifications"));
            }

            Sheet status = sheet(wb, header, "Status today", "Status", "Certificates");
            for (Map<String, Object> row : (List<Map<String, Object>>) summary.get("statusCounts")) {
                addRow(status, date, row.get("label"), row.get("count"));
            }

            Sheet pending = sheet(wb, header, "Pending by faculty", "Faculty", "Not yet collected");
            for (Map<String, Object> row : (List<Map<String, Object>>) summary.get("pendingByFaculty")) {
                addRow(pending, date, row.get("faculty"), row.get("count"));
            }

            Sheet orgs = sheet(wb, header, "Organisations", "Organisation", "Verified by staff", "Verified online", "Total");
            for (Map<String, Object> row : (List<Map<String, Object>>) summary.get("topOrganizations")) {
                addRow(orgs, date, row.get("organization"), row.get("staff"), row.get("online"), row.get("total"));
            }

            Sheet certs = sheet(wb, header, "Certificates", "Certificate ID", "Student ID", "Student name", "Programme",
                    "Department", "Faculty", "Academic year", "Class", "Status", "Verification code", "Date added");
            d.certificates.stream().filter(c -> d.inRange(c.getDateAdded()))
                    .sorted(Comparator.comparing(Certificate::getDateAdded))
                    .forEach(c -> addRow(certs, date, c.getCertificateId(),
                            c.getStudentId() == null ? null : c.getStudentId().getStudentId(), c.getStudentName(),
                            c.getProgramme() == null ? null : c.getProgramme().getProgrammeName(),
                            c.getDepartment() == null ? null : c.getDepartment().getDepartmentName(), facultyOf(c),
                            c.getAcademicYear() == null ? null : c.getAcademicYear().getAcademicYear(), c.getGraduateClass(),
                            c.getStatus() == null ? null : c.getStatus().getLabel(), c.getVerificationCode(), c.getDateAdded()));

            Sheet issued = sheet(wb, header, "Collected", "Student ID", "Student name", "Collected by", "Issued by", "Date");
            d.issues.stream().filter(i -> d.inRange(i.getDateIssued()))
                    .sorted(Comparator.comparing(CertificateIssue::getDateIssued))
                    .forEach(i -> addRow(issued, date, i.getStudentId() == null ? null : i.getStudentId().getStudentId(),
                            i.getStudentId() == null ? null : i.getStudentId().getStudentName(), i.getCollectorName(),
                            i.getUserId() == null ? null : i.getUserId().getFullName(), i.getDateIssued()));

            Sheet verified = sheet(wb, header, "Verifications", "How", "Student ID", "Organisation", "Person / code", "Date");
            d.verifications.stream().filter(v -> d.inRange(v.getDateVerified()))
                    .forEach(v -> addRow(verified, date, "Staff", v.getStudent() == null ? null : v.getStudent().getStudentId(),
                            v.getOrganization(), v.getEmployer(), v.getDateVerified()));
            d.online.stream().filter(o -> d.inRange(o.getCheckedAt()))
                    .forEach(o -> addRow(verified, date, o.isFound() ? "Online" : "Online (code not found)", o.getStudentId(),
                            o.getOrganization(), o.getCode(), o.getCheckedAt()));

            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                Sheet s = wb.getSheetAt(i);
                for (int c = 0; c < s.getRow(0).getLastCellNum(); c++) {
                    s.autoSizeColumn(c);
                }
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static Sheet sheet(Workbook wb, CellStyle header, String name, String... columns) {
        Sheet sheet = wb.createSheet(name);
        Row row = sheet.createRow(0);
        for (int i = 0; i < columns.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(header);
        }
        sheet.createFreezePane(0, 1);
        return sheet;
    }

    private static void addRow(Sheet sheet, CellStyle dateStyle, Object... values) {
        Row row = sheet.createRow(sheet.getLastRowNum() + 1);
        for (int i = 0; i < values.length; i++) {
            Object v = values[i];
            if (v == null) {
                continue;
            }
            Cell cell = row.createCell(i);
            if (v instanceof Number n) {
                cell.setCellValue(n.doubleValue());
            } else if (v instanceof LocalDateTime t) {
                cell.setCellValue(t);
                cell.setCellStyle(dateStyle);
            } else {
                cell.setCellValue(v.toString());
            }
        }
    }
}
