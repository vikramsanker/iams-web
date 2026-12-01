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
@RequestMapping("/clauses")
public class ClauseController extends CrudController<Clause> {

    private final AuditStandardRepository standards;

    public ClauseController(ClauseRepository repo, AuditStandardRepository standards) {
        super(repo, "Clauses", "Clause", "/clauses");
        this.standards = standards;
    }

    @Override protected Clause newInstance() { return new Clause(); }
    @Override protected Sort sort() { return Sort.by("standard.name", "clauseNo"); }

    @Override protected List<Column<Clause>> columns() {
        return List.of(
            Column.<Clause>of("Standard", c -> c.getStandard().getName()),
            Column.<Clause>of("Clause", Clause::getClauseNo),
            Column.<Clause>of("Content", Clause::getContent));
    }

    @Override protected List<Field<Clause>> fields() {
        return List.of(
            Field.<Clause>select("standard", "Standard", Clause::getStandard,
                    Option.of(standards.findAll(Sort.by("name")), AuditStandard::getName)).required(),
            Field.<Clause>text("clauseNo", "Clause no.", Clause::getClauseNo).required().help("For example 7.1.5"),
            Field.<Clause>textarea("content", "Content", Clause::getContent));
    }
}
