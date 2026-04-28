package com.cms.Service;

import com.cms.Model.*;
import com.cms.Repository.*;
import jakarta.transaction.Transactional;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class StudentService {

    @Autowired
    StudentRepository studentRepository;

    @Autowired
    ProgrammeRepository programmeRepository;

    @Autowired
    FacultyRepository facultyRepository;

    @Autowired
    DepartmentRepository departmentRepository;

    @Autowired
    AcademicYearRepository academicYearRepository;
    public Student addStudent(int studentId, String studentName, Faculty faculty, Department department, Programme programme,
                              AcademicYear academicYear) {
        if (studentRepository.existsByStudentId(studentId)) {
            return null;
        }

        Student student = new Student();
        student.setStudentId(studentId);
        student.setStudentName(studentName);
        student.setFaculty(faculty);
        student.setDepartment(department);
        student.setProgramme(programme);
        student.setAcademicYear(academicYear);
        department.setDateAdded(LocalDateTime.now());
        department.setDateEdited(LocalDateTime.now());

        studentRepository.save(student);
        return student;
    }
    // Handles all Students.
    public List<Student> allStudents() {
        return (List<Student>) studentRepository.findAll();
    }

    // Checks exists By Student Id.
    public boolean existsByStudentId(int studentId) {
        return studentRepository.existsByStudentId(studentId);
    }

    // Deletes Student.
    public boolean deleteStudent(int id) {
        if (studentRepository.existsById(id)) {
            studentRepository.deleteById(id);
            return true;
        }
        return false;
    }

    @Transactional
    // Finds By Student Id.
    public Student findByStudentId(int studentId) {
        return studentRepository.findByStudentId(studentId);
    }
    // Imports Student.
    public StudentImportResult importStudent(MultipartFile file) throws IOException {
        List<Student> students = importExcelFile(file);
        List<Student> addedStudents = new ArrayList<>();
        Map<Integer, String> notAddedStudents = new HashMap<>();

        for (Student student : students) {
            int studentId = student.getStudentId();
            AcademicYear academicYear = student.getAcademicYear();
            Faculty faculty = student.getFaculty();
            Department department = student.getDepartment();
            Programme programme = student.getProgramme();

            if (studentRepository.existsById(studentId)) {
                notAddedStudents.put(studentId, "Student ID already exists.");
            } else if (academicYear == null) {
                notAddedStudents.put(studentId, "Academic Year does not exist");
            } else if (faculty == null) {
                notAddedStudents.put(studentId, "Faculty does not exist");
            } else if (department == null) {
                notAddedStudents.put(studentId, "Department does not exist");
            } else if (programme == null) {
                notAddedStudents.put(studentId, "Programme does not exist");
            } else {
                studentRepository.save(student);
                addedStudents.add(student);
            }
        }

        return new StudentImportResult(addedStudents, notAddedStudents);
    }
    // Imports Excel File.
    public List<Student> importExcelFile(MultipartFile file) throws IOException {
        List<Student> students = new ArrayList<>();
        try (InputStream inputStream = file.getInputStream()) {
            Workbook workbook = new XSSFWorkbook(inputStream);
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                if (row.getRowNum() == 0) {
                    continue;
                }
                Student student = new Student();
                student.setStudentId((int) row.getCell(0).getNumericCellValue());

                student.setStudentName(row.getCell(1).getStringCellValue());

                int academicYear = (int) row.getCell(2).getNumericCellValue();
                Optional<AcademicYear> academicYearOptional = academicYearRepository.findById(academicYear);
                academicYearOptional.ifPresent(student::setAcademicYear);

                int facultyId = (int) row.getCell(3).getNumericCellValue();
                Optional<Faculty> facultyOptional = facultyRepository.findById(facultyId);
                facultyOptional.ifPresent(student::setFaculty);

                int departmentId = (int) row.getCell(4).getNumericCellValue();
                Optional<Department> departmentOptional = departmentRepository.findById(departmentId);
                departmentOptional.ifPresent(student::setDepartment);

                int programmeId = (int) row.getCell(5).getNumericCellValue();
                Optional<Programme> programmeOptional = programmeRepository.findById(programmeId);
                programmeOptional.ifPresent(student::setProgramme);

                students.add(student);
            }
        }
        return students;
    }
    // Gets All Faculties.
    public List<Faculty> getAllFaculties() {
        return facultyRepository.findAll();
    }
    // Gets All Departments.
    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }
    // Gets All Programmes.
    public List<Programme> getAllProgrammes() {
        return programmeRepository.findAll();
    }
    // Gets All Academic Years.
    public List<AcademicYear> getAllAcademicYears() {
        return academicYearRepository.findAll();
    }
    // Returns total Students.
    public long totalStudents() {
        return studentRepository.count();
    }
    // Updates Student.
    public Student updateStudent(Student student) {
        Student editedStudent = studentRepository.findById(student.getStudentId())
                .orElseThrow(() -> new RuntimeException("Student not found"));
        editedStudent.setStudentName(student.getStudentName());

        if (student.getFaculty() != null && student.getFaculty().getFacultyId() != 0) {
            Faculty faculty = facultyRepository.findById(student.getFaculty().getFacultyId())
                    .orElseThrow(() -> new RuntimeException("Faculty not found with id: " + student.getFaculty().getFacultyId()));
            editedStudent.setFaculty(faculty);
        } else {
            throw new RuntimeException("Invalid faculty data provided");
        }

        if (student.getDepartment() != null && student.getDepartment().getDepartmentId() != 0) {
            Department department = departmentRepository.findById(student.getDepartment().getDepartmentId())
                    .orElseThrow(() -> new RuntimeException("Department not found with id: " + student.getDepartment().getDepartmentId()));
            editedStudent.setDepartment(department);
        } else {
            throw new RuntimeException("Invalid department data provided");
        }

        if (student.getProgramme() != null && student.getProgramme().getProgrammeId() != 0) {
            Programme programme = programmeRepository.findById(student.getProgramme().getProgrammeId())
                    .orElseThrow(() -> new RuntimeException("Programme not found with id: " + student.getProgramme().getProgrammeId()));
            editedStudent.setProgramme(programme);
        } else {
            throw new RuntimeException("Invalid programme data provided");
        }

        if (student.getAcademicYear() != null && student.getAcademicYear().getId() != 0) {
            AcademicYear academicYear = academicYearRepository.findById(student.getAcademicYear().getId())
                    .orElseThrow(() -> new RuntimeException("Academic Year not found with id: " + student.getAcademicYear().getId()));
            editedStudent.setAcademicYear(academicYear);
        } else {
            throw new RuntimeException("Invalid academic year data provided");
        }

        editedStudent.setDateEdited(LocalDateTime.now());

        return studentRepository.save(editedStudent);
    }

}
