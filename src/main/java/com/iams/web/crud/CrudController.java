package com.iams.web.crud;

import com.iams.domain.BaseEntity;
import com.iams.service.ExcelExportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * List / create / edit / delete / export for a simple table. All database access goes through
 * Spring Data, so values are always sent as parameters, never pasted into SQL.
 */
public abstract class CrudController<T extends BaseEntity> {

    protected final JpaRepository<T, Long> repository;
    private final String title;
    private final String singular;
    private final String basePath;

    @Autowired
    private ExcelExportService excel;

    protected CrudController(JpaRepository<T, Long> repository, String title, String singular, String basePath) {
        this.repository = repository;
        this.title = title;
        this.singular = singular;
        this.basePath = basePath;
    }

    protected abstract T newInstance();
    protected abstract List<Column<T>> columns();
    protected abstract List<Field<T>> fields();

    protected Sort sort() { return Sort.by("id"); }
    protected List<T> findAll() { return repository.findAll(sort()); }
    protected List<RowAction> rowActions() { return List.of(); }
    /** Extra checks beyond the field annotations. */
    protected void validate(T item, BindingResult result) {}
    /** Throw IllegalStateException with a message to refuse a delete. */
    protected void beforeDelete(T item) {}

    @InitBinder("item")
    public void initBinder(WebDataBinder binder) {
        binder.setAllowedFields(fields().stream().map(Field::getName).toArray(String[]::new));
    }

    @ModelAttribute("item")
    public T loadItem(@PathVariable(name = "id", required = false) Long id) {
        if (id == null) return newInstance();
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @ModelAttribute
    public void page(Model model) {
        model.addAttribute("title", title);
        model.addAttribute("singular", singular);
        model.addAttribute("basePath", basePath);
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("rows", findAll());
        model.addAttribute("columns", columns());
        model.addAttribute("rowActions", rowActions());
        return "crud/list";
    }

    @GetMapping("/new")
    public String create(Model model) {
        return form(model);
    }

    @GetMapping("/{id}")
    public String edit(Model model) {
        return form(model);
    }

    protected String form(Model model) {
        model.addAttribute("fields", fields());
        return "crud/form";
    }

    @PostMapping({"", "/{id}"})
    public String save(@Valid @ModelAttribute("item") T item, BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            validate(item, result);
        }
        if (result.hasErrors()) {
            return form(model);
        }
        try {
            repository.saveAndFlush(item);
        } catch (DataIntegrityViolationException e) {
            result.reject("duplicate", "This " + singular.toLowerCase() + " clashes with an existing record (a name or code is already in use).");
            return form(model);
        }
        redirect.addFlashAttribute("message", singular + " saved.");
        return "redirect:" + basePath;
    }

    @PostMapping("/{id}/delete")
    public String delete(@ModelAttribute(name = "item", binding = false) T item, RedirectAttributes redirect) {
        try {
            beforeDelete(item);
            repository.delete(item);
            redirect.addFlashAttribute("message", singular + " deleted.");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            redirect.addFlashAttribute("error", "This " + singular.toLowerCase() + " is used by other records, so it can't be deleted.");
        }
        return "redirect:" + basePath;
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        return excel.download(title, columns(), findAll());
    }
}
