package com.iams.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.security.IamsUserDetailsService;
import com.iams.service.ChecklistLibrary;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs the database-heavy paths (Flyway scripts, reports, NC numbering, binary files) against a real
 * database server. Subclasses start the server in Docker; without Docker they are skipped.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class AbstractDatabaseTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired AppRoleRepository roles;
    @Autowired DepartmentRepository departments;
    @Autowired EmployeeRepository employees;
    @Autowired AuditStandardRepository standards;
    @Autowired RequirementRepository requirements;
    @Autowired FindingCategoryRepository findingCategories;
    @Autowired AuditCycleRepository cycles;
    @Autowired AuditPlanRepository plans;
    @Autowired CorrectiveActionRepository cars;
    @Autowired SopDocumentRepository sops;
    @Autowired ChecklistLibrary library;
    @Autowired PasswordEncoder encoder;
    @Autowired IamsUserDetailsService userDetails;
    @Autowired TransactionTemplate tx;

    private RequestPostProcessor as(String username) {
        return user(userDetails.loadUserByUsername(username));
    }

    private Department dept(String name) {
        Department d = new Department();
        d.setName(name);
        return departments.save(d);
    }

    private Employee employee(String code, String name, Department d) {
        Employee e = new Employee();
        e.setEmpCode(code);
        e.setFirstName(name);
        e.setDepartment(d);
        e.setStatus(EmployeeStatus.ACTIVE);
        return employees.save(e);
    }

    @Test
    void schemaAndCoreWorkflowsWork() throws Exception {
        AppUser admin = users.findByUsername("admin").orElseThrow();
        admin.setMustChangePassword(false);
        users.save(admin);

        Department quality = dept("Quality");
        Department ops = dept("Operations");
        Employee auditor = employee("E1", "Alice", quality);
        Employee auditee = employee("E2", "Bob", ops);
        AppRole role = new AppRole();
        role.setName("Auditor");
        role.getPermissions().add(Permission.AUDIT_CHECKLIST);
        roles.save(role);
        AppUser alice = new AppUser();
        alice.setUsername("alice");
        alice.setEmployee(auditor);
        alice.setRole(role);
        alice.setPasswordHash(encoder.encode("Correct-Horse-9"));
        alice.setMustChangePassword(false);
        users.save(alice);

        // Library import: long text columns.
        library.importTemplate(library.find("01-iso-9001").orElseThrow(), List.of(ops));
        AuditStandard iso = standards.findAll().get(0);
        Requirement req = requirements.findAll().stream().filter(r -> r.getDepartment().getId().equals(ops.getId()))
                .findFirst().orElseThrow();

        FindingCategory nc = new FindingCategory();
        nc.setCode("NC-MIN");
        nc.setDescription("Minor non-conformity");
        nc.setFindingType(FindingType.NON_COMPLIANCE);
        nc.setResponseDays(14);
        findingCategories.save(nc);
        AuditCycle cycle = new AuditCycle();
        cycle.setCode("IA-TEST");
        cycles.save(cycle);
        AuditPlan plan = new AuditPlan();
        plan.setCycle(cycle);
        plan.setStandard(iso);
        plan.setDepartment(ops);
        plan.setAuditor(auditor);
        plan.setPlannedDate(LocalDate.now());
        plans.save(plan);

        // Finding -> draft NC (numbering query) -> issued.
        mvc.perform(post("/checklist/record/" + req.getId()).with(as("alice")).with(csrf())
                .param("cycle", cycle.getId().toString()).param("auditStart", LocalDate.now().toString())
                .param("auditEnd", LocalDate.now().toString()).param("auditeeId", auditee.getId().toString())
                .param("findingCategoryId", nc.getId().toString()).param("objectiveEvidence", "Records missing."))
            .andExpect(status().is3xxRedirection());
        mvc.perform(post("/checklist/complete").with(as("alice")).with(csrf())
                .param("cycle", cycle.getId().toString()).param("department", ops.getId().toString()))
            .andExpect(status().is3xxRedirection());
        CorrectiveAction car = cars.findAll().get(0);
        assertThat(car.getStatus()).isEqualTo(CarStatus.RAISED);
        assertThat(car.getCarNo()).startsWith("NC-" + LocalDate.now().getYear() + "-0001");

        // Grouping and reporting queries.
        mvc.perform(get("/").with(as("admin"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Open NCs")));
        mvc.perform(get("/reports").with(as("admin")).param("cycle", cycle.getId().toString())
                .param("department", ops.getId().toString())).andExpect(status().isOk());
        mvc.perform(get("/corrective-actions").param("view", "all").with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/corrective-actions/export").with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/requirements").with(as("admin"))).andExpect(status().isOk());

        // Binary storage round trip.
        byte[] pdf = ("%PDF-1.4\n" + "x".repeat(200_000) + "\n%%EOF\n").getBytes();
        mvc.perform(multipart("/sop-manage/new").file(new MockMultipartFile("file", "big.pdf", "application/pdf", pdf))
                .with(as("admin")).with(csrf())
                .param("docNo", "SOP-1").param("title", "Big file").param("type", "SOP")
                .param("revision", "1").param("effectiveDate", LocalDate.now().toString()))
            .andExpect(status().is3xxRedirection());
        Long id = sops.findAll().get(0).getId();
        Long rev = tx.execute(st -> sops.findById(id).orElseThrow().getCurrent().getId());
        byte[] back = mvc.perform(get("/sops/" + id + "/revisions/" + rev + "/file").with(as("admin")))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(back).isEqualTo(pdf);
    }
}
