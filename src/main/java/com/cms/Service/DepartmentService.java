package com.cms.Service;

import com.cms.Model.Department;
import com.cms.Model.Faculty;
import com.cms.Repository.DepartmentRepository;
import com.cms.Repository.FacultyRepository;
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
public class DepartmentService {

    @Autowired
    DepartmentRepository departmentRepository;

    @Autowired
    FacultyRepository facultyRepository;
    // Adds Department.
    public Department addDepartment(int departmentId, String departmentName, Faculty faculty) {
        if (departmentRepository.existsByDepartmentId(departmentId)) {
            return null;
        }

        Department department = new Department();
        department.setDepartmentId(departmentId);
        department.setDepartmentName(departmentName);
        department.setFaculty(faculty);
        department.setDateAdded(LocalDateTime.now());
        department.setDateEdited(LocalDateTime.now());

        departmentRepository.save(department);

        return department;
    }
    // Handles all Departments.
    public List<Department> allDepartments() {
        return departmentRepository.findAll();
    }
    // Checks exists By Department Id.
    public boolean existsByDepartmentId(int departmentId) {
        return departmentRepository.existsByDepartmentId(departmentId);
    }
    // Deletes Department.
    public boolean deleteDepartment(int id) {
        if (departmentRepository.existsById(id)) {
            departmentRepository.deleteById(id);
            return true;
        }
        return false;
    }
    // Gets Department By Id.
    public Optional<Department> getDepartmentById(int departmentId) {
        return departmentRepository.getByDepartmentId(departmentId);
    }
    // Finds By Id.
    public Department findById(int departmentId) {
        return departmentRepository.findByDepartmentId(departmentId);
    }
    // Gets All Faculties.
    public List<Faculty> getAllFaculties() {
        return facultyRepository.findAll();
    }
    // Imports Excel File.
    public List<Department> importExcelFile(MultipartFile file) throws IOException {
        List<Department> departments = new ArrayList<>();

        try (InputStream inputStream = file.getInputStream()) {
            Workbook workbook = new XSSFWorkbook(inputStream);
            Sheet sheet = workbook.getSheetAt(0);

            Iterator<Row> rowIterator = sheet.iterator();
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();

                if (row.getRowNum() == 0) {
                    continue;
                }

                Department department = new Department();
                department.setDepartmentId((int) row.getCell(0).getNumericCellValue());
                department.setDepartmentName(row.getCell(1).getStringCellValue());
                int facultyId = (int) row.getCell(2).getNumericCellValue();
                Optional<Faculty> facultyOptional = facultyRepository.getByFacultyId(facultyId);
                if (facultyOptional.isPresent()) {
                    department.setFaculty(facultyOptional.get());
                }
                else {
                    throw new RuntimeException("Faculty not found: " + facultyId);
                }

                departments.add(department);
            }
        }
        return departments;
    }
    // Imports Department.
    public DepartmentImportResult importDepartment(MultipartFile file) throws IOException {
        List<Department> departments = importExcelFile(file);
        List<Department> addedDepartments = new ArrayList<>();
        Map<Integer, String> notAddedDepartments = new HashMap<>();

        for (Department department : departments) {
            int departmentId = department.getDepartmentId();
            String departmentName = department.getDepartmentName();
            Faculty faculty = department.getFaculty();

            if (departmentRepository.existsById(departmentId)) {
                notAddedDepartments.put(departmentId, "Department ID already exists");
            } else if (departmentRepository.existsByDepartmentName(departmentName)) {
                notAddedDepartments.put(departmentId, "Department Name already exists");
            } else if (faculty == null || !facultyRepository.existsById(faculty.getFacultyId())) {
                notAddedDepartments.put(departmentId, "Faculty does not exist");
            } else {
                departmentRepository.save(department);
                addedDepartments.add(department);
            }
        }

        return new DepartmentImportResult(addedDepartments, notAddedDepartments);
    }
    // Returns total Departments.
    public long totalDepartments() {
        return departmentRepository.count();
    }
    // Updates Department.
    public Department updateDepartment(Department department) {
        Department editedDepartment = departmentRepository.findById(department.getDepartmentId())
                .orElseThrow(() -> new RuntimeException("Department not found"));
        editedDepartment.setDepartmentName(department.getDepartmentName());

        if (department.getFaculty() != null && department.getFaculty().getFacultyId() != 0) {
            Faculty faculty = facultyRepository.findById(department.getFaculty().getFacultyId())
                    .orElseThrow(() -> new RuntimeException("Faculty not found with id: " + department.getFaculty().getFacultyId()));
            editedDepartment.setFaculty(faculty);
        } else {
            throw new RuntimeException("Invalid faculty data provided");
        }

        editedDepartment.setDateEdited(LocalDateTime.now());

        return departmentRepository.save(editedDepartment);
    }

}

