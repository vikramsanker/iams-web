package com.iams.web.master;

import com.iams.domain.Department;
import com.iams.repo.DepartmentRepository;
import com.iams.service.ChecklistLibrary;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Browse the checklist library and import a standard in one step. */
@Controller
@RequestMapping("/standards/library")
public class LibraryController {

    private final ChecklistLibrary library;
    private final DepartmentRepository departments;

    public LibraryController(ChecklistLibrary library, DepartmentRepository departments) {
        this.library = library;
        this.departments = departments;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("templates", library.templates());
        model.addAttribute("library", library);
        return "standards/library";
    }

    @GetMapping("/{id}")
    public String show(@PathVariable String id, Model model) {
        model.addAttribute("t", template(id));
        model.addAttribute("imported", library.isImported(template(id)));
        model.addAttribute("departments", departments.findAll(Sort.by("name")));
        return "standards/library-item";
    }

    @PostMapping("/{id}")
    public String importIt(@PathVariable String id,
                           @RequestParam(name = "departments", required = false) List<Long> departmentIds,
                           RedirectAttributes redirect) {
        ChecklistLibrary.Template t = template(id);
        List<Department> chosen = departmentIds == null ? List.of() : departments.findAllById(departmentIds);
        try {
            int n = library.importTemplate(t, chosen);
            redirect.addFlashAttribute("message", "Imported " + t.name() + ": " + t.clauses().size() + " clauses and "
                    + n + " requirements for " + chosen.size() + " department" + (chosen.size() == 1 ? "" : "s")
                    + ". Remove any requirements that don't apply under Requirements.");
            return "redirect:/standards";
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/standards/library/" + id;
        }
    }

    private ChecklistLibrary.Template template(String id) {
        return library.find(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
