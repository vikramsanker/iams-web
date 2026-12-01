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
@RequestMapping("/departments")
public class DepartmentController extends CrudController<Department> {

    public DepartmentController(DepartmentRepository repo) {
        super(repo, "Departments", "Department", "/departments");
    }

    @Override protected Department newInstance() { return new Department(); }
    @Override protected Sort sort() { return Sort.by("name"); }

    @Override protected List<Column<Department>> columns() {
        return List.of(
            Column.<Department>of("Department", Department::getName),
            Column.<Department>of("Division", Department::getDivision));
    }

    @Override protected List<Field<Department>> fields() {
        return List.of(
            Field.<Department>text("name", "Department", Department::getName).required(),
            Field.<Department>text("division", "Division", Department::getDivision));
    }
}
