package com.iams.web;

import com.iams.domain.ExecuteStatus;
import com.iams.domain.Permission;
import com.iams.repo.AuditPlanRepository;
import com.iams.repo.CorrectiveActionRepository;
import com.iams.security.CurrentUser;
import com.iams.service.DashboardService;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The landing dashboard. Organisation-wide figures are shown only to audit managers and report users. */
@Controller
public class HomeController {

    private static final Set<Permission> ORG_VIEW = EnumSet.of(Permission.AUDIT_PLANS, Permission.AUDIT_CYCLES,
            Permission.REPORTS, Permission.CORRECTIVE_ACTIONS);

    private final AuditPlanRepository plans;
    private final CorrectiveActionRepository cars;
    private final DashboardService dashboard;
    private final CurrentUser currentUser;

    public HomeController(AuditPlanRepository plans, CorrectiveActionRepository cars, DashboardService dashboard,
                          CurrentUser currentUser) {
        this.plans = plans;
        this.cars = cars;
        this.dashboard = dashboard;
        this.currentUser = currentUser;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String home(Model model, Authentication auth) {
        LocalDate today = LocalDate.now();
        model.addAttribute("today", today);
        model.addAttribute("todaysAudits", plans.findByPlannedDateOrderByDepartmentName(today));
        model.addAttribute("upcoming", dashboard.upcomingAudits(14));
        currentUser.employee().ifPresent(e -> {
            model.addAttribute("myAudits", plans.findByAuditorAndExecuteStatusInOrderByPlannedDate(e, List.of(ExecuteStatus.PLANNED)));
            model.addAttribute("myTasks", cars.findWaitingFor(e));
        });
        model.addAttribute("linkedToEmployee", currentUser.employee().isPresent());
        Set<String> granted = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());
        boolean orgView = ORG_VIEW.stream().anyMatch(p -> granted.contains(p.getAuthority()));
        if (orgView) {
            model.addAttribute("org", dashboard.orgView());
        }
        model.addAttribute("canSeeRegister", granted.contains(Permission.CORRECTIVE_ACTIONS.getAuthority()));
        return "home";
    }
}
