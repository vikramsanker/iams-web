package com.iams;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.iams.domain.*;
import com.iams.repo.*;
import com.iams.security.IamsUserDetailsService;
import com.iams.service.ChecklistLibrary;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class IamsIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired AppRoleRepository roles;
    @Autowired DepartmentRepository departments;
    @Autowired EmployeeRepository employees;
    @Autowired AuditStandardRepository standards;
    @Autowired ClauseRepository clauses;
    @Autowired RequirementRepository requirements;
    @Autowired FindingCategoryRepository findingCategories;
    @Autowired AuditCycleRepository cycles;
    @Autowired AuditPlanRepository plans;
    @Autowired AuditActualRepository actuals;
    @Autowired ChecklistEntryRepository entries;
    @Autowired PostAuditStatusRepository postStatuses;
    @Autowired PasswordEncoder encoder;
    @Autowired CorrectiveActionRepository cars;
    @Autowired TransactionTemplate tx;
    @Autowired com.iams.service.ChecklistLibrary library;
    @Autowired IamsUserDetailsService userDetails;

    @BeforeEach
    void adminHasChosenOwnPassword() {
        AppUser admin = users.findByUsername("admin").orElseThrow();
        admin.setMustChangePassword(false);
        users.save(admin);
    }

    private RequestPostProcessor as(String username) {
        UserDetails principal = userDetails.loadUserByUsername(username);
        return user(principal);
    }

    private AppUser createUser(String username, Employee employee, Set<Permission> permissions) {
        AppRole role = new AppRole();
        role.setName("Role for " + username);
        role.getPermissions().addAll(permissions);
        roles.save(role);
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setEmployee(employee);
        u.setRole(role);
        u.setPasswordHash(encoder.encode("Correct-Horse-9"));
        u.setMustChangePassword(false);
        return users.save(u);
    }

    private Department dept(String name) {
        Department d = new Department();
        d.setName(name);
        return departments.save(d);
    }

    private Employee employee(String code, String first, Department d) {
        Employee e = new Employee();
        e.setEmpCode(code);
        e.setFirstName(first);
        e.setLastName("Tan");
        e.setDepartment(d);
        e.setStatus(EmployeeStatus.ACTIVE);
        return employees.save(e);
    }

    // ---- Accounts and sign-in -----------------------------------------------------------------

    @Test
    void firstAdminIsCreatedWithTemporaryPasswordAndAllPermissions() {
        AppUser admin = users.findByUsername("admin").orElseThrow();
        assertThat(encoder.matches("Initial-Admin-Pass-1", admin.getPasswordHash())).isTrue();
        assertThat(admin.getPasswordHash()).startsWith("{bcrypt}");
        assertThat(admin.getRole().getPermissions()).containsExactlyInAnyOrder(Permission.values());
    }

    @Test
    void anonymousUsersAreSentToLogin() throws Exception {
        mvc.perform(get("/departments")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void signInWorksAndWrongPasswordIsRejected() throws Exception {
        mvc.perform(formLogin().user("admin").password("Initial-Admin-Pass-1")).andExpect(authenticated());
        mvc.perform(formLogin().user("admin").password("wrong")).andExpect(unauthenticated());
        mvc.perform(formLogin().user("admin' OR '1'='1").password("x")).andExpect(unauthenticated());
    }

    @Test
    void accountLocksAfterFiveWrongPasswords() throws Exception {
        createUser("lockme", null, EnumSet.noneOf(Permission.class));
        for (int i = 0; i < 5; i++) {
            mvc.perform(formLogin().user("lockme").password("wrong")).andExpect(unauthenticated());
        }
        assertThat(users.findByUsername("lockme").orElseThrow().getLockedUntil()).isNotNull();
        // Even the right password is refused while locked.
        mvc.perform(formLogin().user("lockme").password("Correct-Horse-9")).andExpect(unauthenticated());
    }

    @Test
    void resignedEmployeesCannotSignIn() throws Exception {
        Employee e = employee("E-RES", "Resigned", dept("Ops"));
        createUser("gone", e, EnumSet.noneOf(Permission.class));
        e.setStatus(EmployeeStatus.RESIGNED);
        employees.save(e);
        mvc.perform(formLogin().user("gone").password("Correct-Horse-9")).andExpect(unauthenticated());
    }

    @Test
    void temporaryPasswordMustBeChangedFirst() throws Exception {
        AppUser u = createUser("newbie", null, EnumSet.of(Permission.DEPARTMENTS));
        u.setMustChangePassword(true);
        users.save(u);
        mvc.perform(get("/departments").with(as("newbie"))).andExpect(redirectedUrl("/account/password"));

        mvc.perform(post("/account/password").with(as("newbie")).with(csrf())
                .param("currentPassword", "Correct-Horse-9").param("newPassword", "short").param("confirmPassword", "short"))
            .andExpect(status().isOk());
        mvc.perform(post("/account/password").with(as("newbie")).with(csrf())
                .param("currentPassword", "Correct-Horse-9").param("newPassword", "A-much-longer-phrase")
                .param("confirmPassword", "A-much-longer-phrase"))
            .andExpect(redirectedUrl("/"));
        assertThat(users.findByUsername("newbie").orElseThrow().isMustChangePassword()).isFalse();
        mvc.perform(get("/departments").with(as("newbie"))).andExpect(status().isOk());
    }

    // ---- Permissions are enforced on the server ----------------------------------------------

    @Test
    void screensNeedTheMatchingPermission() throws Exception {
        createUser("deptonly", null, EnumSet.of(Permission.DEPARTMENTS));
        mvc.perform(get("/departments").with(as("deptonly"))).andExpect(status().isOk());
        mvc.perform(get("/users").with(as("deptonly"))).andExpect(status().isForbidden());
        mvc.perform(get("/access-rights").with(as("deptonly"))).andExpect(status().isForbidden());
        mvc.perform(post("/roles").with(as("deptonly")).with(csrf()).param("name", "Sneaky")).andExpect(status().isForbidden());
    }

    @Test
    void formsRequireCsrfToken() throws Exception {
        mvc.perform(post("/departments").with(as("admin")).param("name", "No token")).andExpect(status().isForbidden());
    }

    @Test
    void administratorRoleCannotBeStrippedOrDeleted() throws Exception {
        AppRole admin = roles.findByName("Administrator").orElseThrow();
        mvc.perform(post("/access-rights/" + admin.getId()).with(as("admin")).with(csrf()).param("permissions", "REPORTS"))
            .andExpect(redirectedUrl("/access-rights"));
        mvc.perform(post("/roles/" + admin.getId() + "/delete").with(as("admin")).with(csrf()));
        assertThat(roles.findByName("Administrator").orElseThrow().getPermissions()).hasSize(Permission.values().length);
    }

    // ---- Every page renders --------------------------------------------------------------------

    @Test
    void everyScreenRendersForAdmin() throws Exception {
        seedAuditData();
        for (Permission p : Permission.values()) {
            mvc.perform(get(p.getPath()).with(as("admin"))).andExpect(status().isOk());
        }
        for (String path : new String[] {"/", "/account/password", "/departments/new", "/employees/new", "/roles/new",
                "/standards/new", "/clauses/new", "/requirements/new", "/finding-categories/new",
                "/audit-cycles/new", "/audit-plans/new", "/users/new", "/audit-plans/post-audit", "/car",
                "/standards/library", "/standards/library/01-iso-9001", "/sops", "/sops/welcome", "/sop-manage/new", "/standards/library/14-patient-safety",
                "/corrective-actions?view=overdue", "/corrective-actions?view=closed", "/corrective-actions?view=draft"}) {
            mvc.perform(get(path).with(as("admin"))).andExpect(status().isOk());
        }
        AuditPlan plan = plans.findAll().get(0);
        mvc.perform(get("/audit-plans/" + plan.getId()).with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/audit-plans/" + plan.getId() + "/actual").with(as("admin"))).andExpect(status().isOk());
        mvc.perform(get("/reports").with(as("admin")).param("cycle", plan.getCycle().getId().toString())
                .param("department", plan.getDepartment().getId().toString())).andExpect(status().isOk());
        for (Permission p : EnumSet.of(Permission.DEPARTMENTS, Permission.EMPLOYEES, Permission.REQUIREMENTS, Permission.AUDIT_PLANS)) {
            mvc.perform(get(p.getPath() + "/export").with(as("admin")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("application/vnd.openxmlformats")));
        }
        mvc.perform(get("/departments/999999").with(as("admin"))).andExpect(status().isNotFound());
    }

    // ---- Master data ---------------------------------------------------------------------------

    @Test
    void createDepartmentAndRejectDuplicate() throws Exception {
        mvc.perform(post("/departments").with(as("admin")).with(csrf()).param("name", "Quality").param("division", "Ops"))
            .andExpect(redirectedUrl("/departments"));
        mvc.perform(post("/departments").with(as("admin")).with(csrf()).param("name", "Quality"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("clashes with an existing record")));
        assertThat(departments.findAll()).extracting(Department::getName).containsExactly("Quality");
    }

    @Test
    void textThatLooksLikeSqlIsStoredAsPlainText() throws Exception {
        String nasty = "x'; DROP TABLE department; --";
        mvc.perform(post("/departments").with(as("admin")).with(csrf()).param("name", nasty))
            .andExpect(redirectedUrl("/departments"));
        assertThat(departments.findAll()).extracting(Department::getName).contains(nasty);
    }

    @Test
    void cannotOverwriteIdThroughForm() throws Exception {
        Department a = dept("Alpha");
        dept("Beta");
        mvc.perform(post("/departments/" + a.getId()).with(as("admin")).with(csrf()).param("name", "Alpha2").param("id", "999"))
            .andExpect(redirectedUrl("/departments"));
        assertThat(departments.findById(a.getId()).orElseThrow().getName()).isEqualTo("Alpha2");
    }

    // ---- The audit workflow ----------------------------------------------------------------------

    private record Seed(Department audited, Employee auditor, Employee auditee, Requirement requirement,
                        FindingCategory nc, AuditCycle cycle, AuditStandard standard) {}

    private Seed seedAuditData() {
        Department qa = dept("QA");
        Department lab = dept("Lab");
        Employee auditor = employee("E1", "Alice", qa);
        Employee auditee = employee("E2", "Bob", lab);
        AuditStandard std = new AuditStandard();
        std.setName("ISO/IEC 17025:2017");
        standards.save(std);
        Clause cl = new Clause();
        cl.setStandard(std);
        cl.setClauseNo("6.4.7");
        cl.setContent("Calibration programme");
        clauses.save(cl);
        Requirement r = new Requirement();
        r.setClause(cl);
        r.setDepartment(lab);
        r.setRequirementText("Equipment is calibrated before use.");
        requirements.save(r);
        FindingCategory nc = new FindingCategory();
        nc.setCode("NC-MIN");
        nc.setDescription("Minor non-conformity");
        nc.setFindingType(FindingType.NON_COMPLIANCE);
        findingCategories.save(nc);
        AuditCycle cycle = new AuditCycle();
        cycle.setCode("IA-2026-01");
        cycles.save(cycle);
        AuditPlan p = new AuditPlan();
        p.setCycle(cycle);
        p.setStandard(std);
        p.setDepartment(lab);
        p.setAuditor(auditor);
        p.setPlannedDate(LocalDate.now());
        plans.save(p);
        return new Seed(lab, auditor, auditee, r, nc, cycle, std);
    }

    @Test
    void auditorCannotAuditOwnDepartment() throws Exception {
        Seed s = seedAuditData();
        mvc.perform(post("/audit-plans").with(as("admin")).with(csrf())
                .param("cycle", s.cycle().getId().toString())
                .param("standard", s.standard().getId().toString())
                .param("department", s.audited().getId().toString())
                .param("auditor", s.auditee().getId().toString())
                .param("plannedDate", "2026-12-01")
                .param("executeStatus", "PLANNED"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("can&#39;t audit their own department")));
        assertThat(plans.count()).isEqualTo(1);
    }

    @Test
    void fullAuditWorkflow() throws Exception {
        Seed s = seedAuditData();
        createUser("alice", s.auditor(), EnumSet.of(Permission.AUDIT_CHECKLIST));
        createUser("eve", employee("E3", "Eve", s.audited()), EnumSet.of(Permission.AUDIT_CHECKLIST));
        String cycleId = s.cycle().getId().toString();
        String deptId = s.audited().getId().toString();

        mvc.perform(get("/checklist").with(as("alice")).param("cycle", cycleId).param("department", deptId))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Equipment is calibrated before use.")));

        // Someone who is not the planned auditor can't record findings.
        mvc.perform(post("/checklist/record/" + s.requirement().getId()).with(as("eve")).with(csrf())
                .param("cycle", cycleId).param("auditStart", "2026-11-24").param("auditEnd", "2026-11-24")
                .param("auditeeId", s.auditee().getId().toString()).param("findingCategoryId", s.nc().getId().toString()))
            .andExpect(status().isForbidden());

        mvc.perform(post("/checklist/record/" + s.requirement().getId()).with(as("alice")).with(csrf())
                .param("cycle", cycleId).param("auditStart", "2026-11-24").param("auditEnd", "2026-11-24")
                .param("auditeeId", s.auditee().getId().toString()).param("findingCategoryId", s.nc().getId().toString())
                .param("objectiveEvidence", "=HYPERLINK(\"http://example.com\") & <script>"))
            .andExpect(redirectedUrl("/checklist?cycle=" + cycleId + "&department=" + deptId));
        assertThat(entries.count()).isEqualTo(1);

        // Recording the same requirement twice is refused.
        mvc.perform(post("/checklist/record/" + s.requirement().getId()).with(as("alice")).with(csrf())
                .param("cycle", cycleId).param("auditStart", "2026-11-24").param("auditEnd", "2026-11-24")
                .param("auditeeId", s.auditee().getId().toString()).param("findingCategoryId", s.nc().getId().toString()));
        assertThat(entries.count()).isEqualTo(1);

        mvc.perform(get("/checklist/export").with(as("alice")).param("cycle", cycleId).param("department", deptId))
            .andExpect(status().isOk());

        mvc.perform(post("/checklist/complete").with(as("alice")).with(csrf()).param("cycle", cycleId).param("department", deptId))
            .andExpect(status().is3xxRedirection());
        AuditPlan plan = plans.findAll().get(0);
        assertThat(plan.getExecuteStatus()).isEqualTo(ExecuteStatus.COMPLETED_BY_AUDITOR);

        // Once complete, findings are frozen.
        Long entryId = entries.findAll().get(0).getId();
        mvc.perform(get("/checklist/entries/" + entryId).with(as("alice"))).andExpect(status().isForbidden());

        mvc.perform(post("/audit-plans/" + plan.getId() + "/actual").with(as("admin")).with(csrf())
                .param("auditDate", "2026-11-24").param("auditorId", s.auditor().getId().toString())
                .param("status", "COMPLETED").param("comments", "Done"))
            .andExpect(redirectedUrl("/audit-plans"));
        AuditPlan after = plans.findById(plan.getId()).orElseThrow();
        assertThat(after.getExecuteStatus()).isEqualTo(ExecuteStatus.COMPLETED);
        assertThat(after.getComments()).isNull();
        assertThat(actuals.findByPlan(after)).isPresent();

        mvc.perform(post("/audit-plans/post-audit/" + cycleId + "/" + deptId).with(as("admin")).with(csrf())
                .param("circulatedDate", "2026-11-25").param("receivedDate", "2026-11-28")
                .param("closeStatus", "CLOSED"))
            .andExpect(status().isOk());
        mvc.perform(post("/audit-plans/post-audit/" + cycleId + "/" + deptId).with(as("admin")).with(csrf())
                .param("circulatedDate", "2026-11-25").param("receivedDate", "2026-11-28").param("verifiedDate", "2026-12-05")
                .param("closeStatus", "CLOSED"))
            .andExpect(redirectedUrl("/audit-plans/post-audit"));
        assertThat(postStatuses.findByCycleAndDepartment(s.cycle(), s.audited())).isPresent();

        mvc.perform(get("/reports").with(as("admin")).param("cycle", cycleId).param("department", deptId))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Minor non-conformity")));
        mvc.perform(get("/reports/status/export").with(as("admin")).param("cycle", cycleId)).andExpect(status().isOk());
    }

    @Test
    void adminCanCreateUserWithTemporaryPassword() throws Exception {
        Seed s = seedAuditData();
        AppRole role = new AppRole();
        role.setName("Auditor");
        role.getPermissions().add(Permission.AUDIT_CHECKLIST);
        roles.save(role);
        mvc.perform(post("/users/new").with(as("admin")).with(csrf())
                .param("username", "alice").param("employeeId", s.auditor().getId().toString())
                .param("roleId", role.getId().toString()).param("enabled", "true").param("newPassword", "Temp-Password-123"))
            .andExpect(redirectedUrl("/users"));
        AppUser alice = users.findByUsername("alice").orElseThrow();
        assertThat(alice.isMustChangePassword()).isTrue();
        assertThat(alice.getPasswordHash()).doesNotContain("Temp-Password-123");
        // The form never sends a password back.
        mvc.perform(get("/users/" + alice.getId()).with(as("admin")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(alice.getPasswordHash()))));
    }

    // ---- Checklist library -------------------------------------------------------------------

    @Test
    void importStandardFromLibrary() throws Exception {
        Department ops = dept("Operations");
        Department hr = dept("HR");
        ChecklistLibrary.Template t = library.find("12-data-protection").orElseThrow();
        mvc.perform(post("/standards/library/12-data-protection").with(as("admin")).with(csrf())
                .param("departments", ops.getId().toString()).param("departments", hr.getId().toString()))
            .andExpect(redirectedUrl("/standards"));
        assertThat(standards.findAll()).extracting(AuditStandard::getName).contains("Data Protection & Privacy");
        assertThat(clauses.count()).isEqualTo(t.clauses().size());
        assertThat(requirements.count()).isEqualTo(2L * t.questionCount());
        // A second import is refused rather than duplicating.
        mvc.perform(post("/standards/library/12-data-protection").with(as("admin")).with(csrf())
                .param("departments", ops.getId().toString()))
            .andExpect(redirectedUrl("/standards/library/12-data-protection"));
        assertThat(requirements.count()).isEqualTo(2L * t.questionCount());
        // Importing needs at least one department.
        mvc.perform(post("/standards/library/01-iso-9001").with(as("admin")).with(csrf()))
            .andExpect(redirectedUrl("/standards/library/01-iso-9001"));
        assertThat(standards.count()).isEqualTo(1);
    }

    @Test
    void libraryFilesAreWellFormed() {
        assertThat(library.templates()).hasSizeGreaterThanOrEqualTo(15);
        assertThat(library.templates()).extracting(ChecklistLibrary.Template::name).doesNotHaveDuplicates();
        assertThat(library.templates()).allSatisfy(t -> {
            assertThat(t.clauses()).isNotEmpty();
            assertThat(t.clauses()).allSatisfy(c -> {
                assertThat(c.questions()).isNotEmpty();
                assertThat(c.number().length()).isLessThanOrEqualTo(30);
                assertThat(c.questions()).allSatisfy(q -> assertThat(q.text().length()).isLessThanOrEqualTo(4000));
            });
        });
    }

    // ---- Nonconformity life cycle -------------------------------------------------------------

    @Test
    void nonconformityLifeCycle() throws Exception {
        Seed s = seedAuditData();
        createUser("alice", s.auditor(), EnumSet.of(Permission.AUDIT_CHECKLIST));
        createUser("bob", s.auditee(), EnumSet.noneOf(Permission.class));
        createUser("eve", employee("E9", "Eve", s.audited()), EnumSet.noneOf(Permission.class));
        String cycleId = s.cycle().getId().toString();
        String deptId = s.audited().getId().toString();

        // A non-compliant finding raises a draft NC that only the auditor can see.
        mvc.perform(post("/checklist/record/" + s.requirement().getId()).with(as("alice")).with(csrf())
                .param("cycle", cycleId).param("auditStart", "2026-11-24").param("auditEnd", "2026-11-24")
                .param("auditeeId", s.auditee().getId().toString()).param("findingCategoryId", s.nc().getId().toString())
                .param("objectiveEvidence", "Two of five instruments past calibration due date."))
            .andExpect(status().is3xxRedirection());
        CorrectiveAction nc = cars.findAll().get(0);
        String url = "/car/" + nc.getId();
        assertThat(nc.getStatus()).isEqualTo(CarStatus.DRAFT);
        assertThat(nc.getStatement()).contains("6.4.7").contains("past calibration due date");
        mvc.perform(get(url).with(as("alice"))).andExpect(status().isOk());
        mvc.perform(get(url).with(as("bob"))).andExpect(status().isForbidden());

        // Completing the audit issues it to the auditee.
        mvc.perform(post("/checklist/complete").with(as("alice")).with(csrf()).param("cycle", cycleId).param("department", deptId));
        nc = cars.findById(nc.getId()).orElseThrow();
        assertThat(nc.getStatus()).isEqualTo(CarStatus.RAISED);
        assertThat(nc.getResponseDue()).isEqualTo(LocalDate.now().plusDays(30));
        mvc.perform(get(url).with(as("bob"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Your response")));
        mvc.perform(get(url).with(as("eve"))).andExpect(status().isForbidden());
        mvc.perform(get("/car").with(as("bob"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString(nc.getCarNo())));

        // Auditee response: incomplete is rejected, complete goes to the auditor.
        String target = LocalDate.now().plusDays(30).toString();
        mvc.perform(post(url + "/response").with(as("bob")).with(csrf()).param("rootCause", "").param("targetDate", target))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Describe the root cause.")));
        assertThat(cars.findById(nc.getId()).orElseThrow().getStatus()).isEqualTo(CarStatus.RAISED);
        respond(url);
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.RESPONSE_SUBMITTED);

        // Only the auditor reviews; returning needs a reason.
        mvc.perform(post(url + "/review").with(as("bob")).with(csrf()).param("decision", "accept")).andExpect(status().isForbidden());
        mvc.perform(post(url + "/review").with(as("alice")).with(csrf()).param("decision", "return"));
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.RESPONSE_SUBMITTED);
        mvc.perform(post(url + "/review").with(as("alice")).with(csrf()).param("decision", "return").param("comment", "Root cause is a symptom."));
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.RAISED);
        respond(url);
        mvc.perform(post(url + "/review").with(as("alice")).with(csrf()).param("decision", "accept"));
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.ACTION_IN_PROGRESS);

        // Evidence: needs files; only accepted types.
        mvc.perform(post(url + "/evidence").with(as("bob")).with(csrf()).param("summary", "Done"));
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.ACTION_IN_PROGRESS);
        mvc.perform(multipart(url + "/files").file(new MockMultipartFile("files", "virus.exe", "application/octet-stream", new byte[] {1, 2}))
                .with(as("bob")).with(csrf()));
        assertThat(fileCount(nc)).isZero();
        mvc.perform(multipart(url + "/files").file(new MockMultipartFile("files", "../../cal-cert.pdf", "application/pdf", "%PDF-1.4 test".getBytes()))
                .with(as("bob")).with(csrf()))
            .andExpect(redirectedUrl(url));
        assertThat(fileCount(nc)).isEqualTo(1);
        CorrectiveAction ncRef = nc;
        Long fileId = tx.execute(st -> cars.findById(ncRef.getId()).orElseThrow().getAttachments().get(0).getId());
        String storedName = tx.execute(st -> cars.findById(ncRef.getId()).orElseThrow().getAttachments().get(0).getFileName());
        assertThat(storedName).isEqualTo("cal-cert.pdf");
        mvc.perform(get(url + "/files/" + fileId).with(as("alice")))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));
        mvc.perform(get(url + "/files/" + fileId).with(as("eve"))).andExpect(status().isForbidden());

        mvc.perform(post(url + "/evidence").with(as("bob")).with(csrf()).param("summary", "Instruments recalibrated; register updated."));
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.EVIDENCE_SUBMITTED);

        // Auditor rejects with a reason; submitted files can no longer be removed.
        mvc.perform(post(url + "/verify").with(as("alice")).with(csrf()).param("decision", "reject").param("comment", "Certificate unsigned."));
        assertThat(ncStatus(nc)).isEqualTo(CarStatus.ACTION_IN_PROGRESS);
        mvc.perform(post(url + "/files/" + fileId + "/delete").with(as("bob")).with(csrf()));
        assertThat(fileCount(nc)).isEqualTo(1);

        mvc.perform(multipart(url + "/files").file(new MockMultipartFile("files", "signed-cert.pdf", "application/pdf", "%PDF-1.4 signed".getBytes()))
                .with(as("bob")).with(csrf()));
        mvc.perform(post(url + "/evidence").with(as("bob")).with(csrf()).param("summary", "Signed certificate added."));
        mvc.perform(post(url + "/verify").with(as("alice")).with(csrf()).param("decision", "close").param("comment", "Effective."));
        CorrectiveAction closed = cars.findById(nc.getId()).orElseThrow();
        assertThat(closed.getStatus()).isEqualTo(CarStatus.CLOSED);
        assertThat(closed.getClosedDate()).isEqualTo(LocalDate.now());
        List<String> eventTypes = tx.execute(st -> cars.findById(ncRef.getId()).orElseThrow().getEvents().stream()
                .map(CarEvent::getType).toList());
        assertThat(eventTypes)
            .contains(CarEvent.CREATED, CarEvent.RAISED, CarEvent.RESPONSE_RETURNED, CarEvent.RESPONSE_ACCEPTED,
                      CarEvent.EVIDENCE_REJECTED, CarEvent.CLOSED);

        // Dashboard: managers see figures, everyone sees their own work.
        mvc.perform(get("/").with(as("admin"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Open NCs")));
        mvc.perform(get("/").with(as("bob"))).andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Waiting for you")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Open NCs"))));
        mvc.perform(get("/corrective-actions").with(as("bob"))).andExpect(status().isForbidden());
        mvc.perform(get("/corrective-actions/export").with(as("admin"))).andExpect(status().isOk());
    }

    @Test
    void compliantFindingRaisesNoNc() throws Exception {
        Seed s = seedAuditData();
        createUser("alice", s.auditor(), EnumSet.of(Permission.AUDIT_CHECKLIST));
        FindingCategory ok = new FindingCategory();
        ok.setCode("C");
        ok.setDescription("Conforms");
        ok.setFindingType(FindingType.COMPLIANCE);
        findingCategories.save(ok);
        mvc.perform(post("/checklist/record/" + s.requirement().getId()).with(as("alice")).with(csrf())
                .param("cycle", s.cycle().getId().toString()).param("auditStart", "2026-11-24").param("auditEnd", "2026-11-24")
                .param("auditeeId", s.auditee().getId().toString()).param("findingCategoryId", ok.getId().toString()));
        assertThat(cars.count()).isZero();
    }

    private void respond(String url) throws Exception {
        mvc.perform(post(url + "/response").with(as("bob")).with(csrf())
                .param("rootCause", "Calibration reminders were switched off.")
                .param("correction", "Instruments withdrawn and sent for calibration.")
                .param("correctiveActionPlan", "Reminders re-enabled and checked monthly.")
                .param("targetDate", LocalDate.now().plusDays(30).toString()))
            .andExpect(status().is3xxRedirection());
    }

    private int fileCount(CorrectiveAction nc) {
        return tx.execute(st -> cars.findById(nc.getId()).orElseThrow().getAttachments().size());
    }

    private CarStatus ncStatus(CorrectiveAction nc) {
        return cars.findById(nc.getId()).orElseThrow().getStatus();
    }
}
