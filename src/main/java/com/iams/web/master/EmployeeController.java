package com.iams.web.master;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.web.crud.*;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/employees")
public class EmployeeController extends CrudController<Employee> {

    private final DepartmentRepository departments;

    public EmployeeController(EmployeeRepository repo, DepartmentRepository departments) {
        super(repo, "Employees", "Employee", "/employees");
        this.departments = departments;
    }

    @Override protected Employee newInstance() { return new Employee(); }
    @Override protected Sort sort() { return Sort.by("firstName", "lastName"); }

    @Override protected List<Column<Employee>> columns() {
        return List.of(
            Column.<Employee>of("Emp. ID", Employee::getEmpCode),
            Column.<Employee>of("Name", Employee::getFullName),
            Column.<Employee>of("Email", Employee::getEmail),
            Column.<Employee>of("Department", e -> e.getDepartment() == null ? null : e.getDepartment().getName()),
            Column.<Employee>of("Gender", Employee::getGender),
            Column.<Employee>of("Status", Employee::getStatus),
            Column.<Employee>of("Date of birth", Employee::getDateOfBirth));
    }

    @Override protected List<Field<Employee>> fields() {
        return List.of(
            Field.<Employee>text("empCode", "Employee ID", Employee::getEmpCode).required(),
            Field.<Employee>text("firstName", "First name", Employee::getFirstName).required(),
            Field.<Employee>text("middleName", "Middle name", Employee::getMiddleName),
            Field.<Employee>text("lastName", "Last name", Employee::getLastName),
            Field.<Employee>email("email", "Email", Employee::getEmail),
            Field.<Employee>select("gender", "Gender", Employee::getGender, Option.of(Gender.class)),
            Field.<Employee>select("department", "Department", Employee::getDepartment,
                    Option.of(departments.findAll(Sort.by("name")), Department::getName)).required(),
            Field.<Employee>select("status", "Status", Employee::getStatus, Option.of(EmployeeStatus.class)).required()
                    .help("Resigned employees can no longer sign in."),
            Field.<Employee>date("dateOfBirth", "Date of birth", Employee::getDateOfBirth));
    }

    @Override protected void validate(Employee item, BindingResult result) {
        if (item.getDepartment() == null) {
            result.rejectValue("department", "required", "Choose a department.");
        }
    }
}
