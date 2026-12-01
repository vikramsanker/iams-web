package com.iams.service;

import com.iams.domain.AuditStandard;
import com.iams.domain.Clause;
import com.iams.domain.Department;
import com.iams.domain.Requirement;
import com.iams.repo.AuditStandardRepository;
import com.iams.repo.ClauseRepository;
import com.iams.repo.RequirementRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ready-made checklists for common standards, read from {@code classpath:library/*.checklist}
 * (format described in library/README.txt). Importing one creates the standard, its clauses and a
 * requirement per question for each chosen department.
 */
@Service
public class ChecklistLibrary {

    public record Question(String text, String evidence) {}

    public record LibraryClause(String number, String title, List<Question> questions) {}

    public record Template(String id, String name, String title, String industries, List<LibraryClause> clauses) {
        public int questionCount() {
            return clauses.stream().mapToInt(c -> c.questions().size()).sum();
        }
    }

    private final List<Template> templates;
    private final AuditStandardRepository standards;
    private final ClauseRepository clauses;
    private final RequirementRepository requirements;

    public ChecklistLibrary(AuditStandardRepository standards, ClauseRepository clauses, RequirementRepository requirements) {
        this.standards = standards;
        this.clauses = clauses;
        this.requirements = requirements;
        this.templates = load();
    }

    public List<Template> templates() {
        return templates;
    }

    public Optional<Template> find(String id) {
        return templates.stream().filter(t -> t.id().equals(id)).findFirst();
    }

    public Optional<Template> findByName(String name) {
        return templates.stream().filter(t -> t.name().equals(name)).findFirst();
    }

    /** Whether a standard with this template's name already exists. */
    public boolean isImported(Template t) {
        return standards.findAll().stream().anyMatch(s -> s.getName().equalsIgnoreCase(t.name()));
    }

    /** Imports a template, giving every question to each of the departments. Returns the number of requirements created. */
    @Transactional
    public int importTemplate(Template t, Collection<Department> departments) {
        if (isImported(t)) {
            throw new IllegalStateException("“" + t.name() + "” is already in your standards.");
        }
        if (departments.isEmpty()) {
            throw new IllegalStateException("Choose at least one department.");
        }
        AuditStandard s = new AuditStandard();
        s.setName(t.name());
        s = standards.save(s);
        int created = 0;
        for (LibraryClause lc : t.clauses()) {
            Clause c = new Clause();
            c.setStandard(s);
            c.setClauseNo(lc.number());
            c.setContent(lc.title());
            c = clauses.save(c);
            for (Department d : departments) {
                for (Question q : lc.questions()) {
                    Requirement r = new Requirement();
                    r.setClause(c);
                    r.setDepartment(d);
                    r.setSubheader(lc.title());
                    r.setRequirementText(q.text());
                    r.setObjectiveEvidence(q.evidence());
                    requirements.save(r);
                    created++;
                }
            }
        }
        return created;
    }

    // ---- Parsing ----------------------------------------------------------------------------

    private static List<Template> load() {
        try {
            Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath*:library/*.checklist");
            List<Template> out = new ArrayList<>();
            for (Resource r : Arrays.stream(files).sorted(Comparator.comparing(Resource::getFilename)).toList()) {
                String text = new String(r.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                out.add(parse(r.getFilename().replace(".checklist", ""), text));
            }
            return List.copyOf(out);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the checklist library", e);
        }
    }

    static Template parse(String id, String text) {
        String name = null, title = "", industries = "";
        List<LibraryClause> clauses = new ArrayList<>();
        List<Question> current = null;
        int lineNo = 0;
        for (String raw : text.split("\\R")) {
            lineNo++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("@name ")) name = line.substring(6).strip();
            else if (line.startsWith("@title ")) title = line.substring(7).strip();
            else if (line.startsWith("@industries ")) industries = line.substring(12).strip();
            else if (line.startsWith("== ")) {
                String[] parts = line.substring(3).split("\\|", 2);
                current = new ArrayList<>();
                clauses.add(new LibraryClause(parts[0].strip(), parts.length > 1 ? parts[1].strip() : "", current));
            } else if (line.startsWith("- ") && current != null) {
                String[] parts = line.substring(2).split("\\|", 2);
                current.add(new Question(parts[0].strip(), parts.length > 1 ? parts[1].strip() : null));
            } else {
                throw new IllegalStateException("Checklist library file " + id + ", line " + lineNo + ": can't read \"" + line + "\"");
            }
        }
        if (name == null) throw new IllegalStateException("Checklist library file " + id + " has no @name line");
        return new Template(id, name, title, industries, List.copyOf(clauses));
    }
}
