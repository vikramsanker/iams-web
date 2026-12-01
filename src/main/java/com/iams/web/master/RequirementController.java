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
@RequestMapping("/requirements")
public class RequirementController extends CrudController<Requirement> {

    private final ClauseRepository clauses;
    private final DepartmentRepository departments;

    public RequirementController(RequirementRepository repo, ClauseRepository clauses, DepartmentRepository departments) {
        super(repo, "Requirements", "Requirement", "/requirements");
        this.clauses = clauses;
        this.departments = departments;
    }

    @Override protected Requirement newInstance() { return new Requirement(); }
    @Override protected Sort sort() { return Sort.by("clause.standard.name", "clause.clauseNo", "department.name"); }

    @Override protected List<Column<Requirement>> columns() {
        return List.of(
            Column.<Requirement>of("Standard", r -> r.getClause().getStandard().getName()),
            Column.<Requirement>of("Clause", r -> r.getClause().getClauseNo()),
            Column.<Requirement>of("Department", r -> r.getDepartment().getName()),
            Column.<Requirement>of("Subheader", Requirement::getSubheader),
            Column.<Requirement>of("Requirement", Requirement::getRequirementText),
            Column.<Requirement>of("Potential objective evidence", Requirement::getObjectiveEvidence));
    }

    @Override protected List<Field<Requirement>> fields() {
        return List.of(
            Field.<Requirement>select("clause", "Standard / clause", Requirement::getClause,
                    Option.of(clauses.findAll(Sort.by("standard.name", "clauseNo")), Clause::toString)).required(),
            Field.<Requirement>select("department", "Department", Requirement::getDepartment,
                    Option.of(departments.findAll(Sort.by("name")), Department::getName)).required(),
            Field.<Requirement>text("subheader", "Subheader", Requirement::getSubheader),
            Field.<Requirement>textarea("requirementText", "Requirement", Requirement::getRequirementText).required(),
            Field.<Requirement>textarea("objectiveEvidence", "Potential objective evidence", Requirement::getObjectiveEvidence));
    }
}
