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
@RequestMapping("/standards")
public class StandardController extends CrudController<AuditStandard> {

    public StandardController(AuditStandardRepository repo) {
        super(repo, "Standards & Criteria", "Standard", "/standards");
    }

    @Override protected AuditStandard newInstance() { return new AuditStandard(); }
    @Override protected Sort sort() { return Sort.by("name"); }

    @Override protected List<Column<AuditStandard>> columns() {
        return List.of(Column.<AuditStandard>of("Standard", AuditStandard::getName));
    }

    @Override protected List<Field<AuditStandard>> fields() {
        return List.of(Field.<AuditStandard>text("name", "Standard", AuditStandard::getName).required()
                .help("What you audit against: an ISO standard, a regulation, a customer requirement or an internal policy. "
                        + "Or import a ready-made one from the checklist library."));
    }
}
