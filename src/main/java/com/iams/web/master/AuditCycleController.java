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
@RequestMapping("/audit-cycles")
public class AuditCycleController extends CrudController<AuditCycle> {

    public AuditCycleController(AuditCycleRepository repo) {
        super(repo, "Audit Cycles", "Audit cycle", "/audit-cycles");
    }

    @Override protected AuditCycle newInstance() { return new AuditCycle(); }
    @Override protected Sort sort() { return Sort.by(Sort.Direction.DESC, "code"); }

    @Override protected List<Column<AuditCycle>> columns() {
        return List.of(
            Column.<AuditCycle>of("Audit cycle", AuditCycle::getCode),
            Column.<AuditCycle>of("Description", AuditCycle::getDescription));
    }

    @Override protected List<Field<AuditCycle>> fields() {
        return List.of(
            Field.<AuditCycle>text("code", "Audit cycle ID", AuditCycle::getCode).required().help("For example IA-2026-01"),
            Field.<AuditCycle>text("description", "Description", AuditCycle::getDescription));
    }
}
