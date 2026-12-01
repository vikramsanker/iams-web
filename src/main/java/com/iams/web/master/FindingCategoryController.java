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
@RequestMapping("/finding-categories")
public class FindingCategoryController extends CrudController<FindingCategory> {

    public FindingCategoryController(FindingCategoryRepository repo) {
        super(repo, "Finding Categories", "Finding category", "/finding-categories");
    }

    @Override protected FindingCategory newInstance() { return new FindingCategory(); }
    @Override protected Sort sort() { return Sort.by("code"); }

    @Override protected List<Column<FindingCategory>> columns() {
        return List.of(
            Column.<FindingCategory>of("Code", FindingCategory::getCode),
            Column.<FindingCategory>of("Description", FindingCategory::getDescription),
            Column.<FindingCategory>of("Type", FindingCategory::getFindingType),
            Column.<FindingCategory>of("Response days", FindingCategory::getResponseDays));
    }

    @Override protected List<Field<FindingCategory>> fields() {
        return List.of(
            Field.<FindingCategory>text("code", "Code", FindingCategory::getCode).required().help("For example NC-MAJ, NC-MIN, OFI, C"),
            Field.<FindingCategory>text("description", "Description", FindingCategory::getDescription).required(),
            Field.<FindingCategory>select("findingType", "Type", FindingCategory::getFindingType, Option.of(FindingType.class)).required(),
            Field.<FindingCategory>number("responseDays", "Days for auditee response", FindingCategory::getResponseDays)
                    .help("Non-compliance only: how long the auditee has to submit root cause and actions. Default 30."));
    }
}
