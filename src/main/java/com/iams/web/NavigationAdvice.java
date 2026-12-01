package com.iams.web;

import com.iams.domain.Permission;
import com.iams.security.CurrentUser;
import com.iams.security.IamsPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Builds the menu from the permissions the signed-in user actually holds. */
@ControllerAdvice
public class NavigationAdvice {

    private final CurrentUser currentUser;
    private final com.iams.repo.CorrectiveActionRepository cars;
    private final com.iams.config.Organisation organisation;

    public NavigationAdvice(CurrentUser currentUser, com.iams.repo.CorrectiveActionRepository cars,
                            com.iams.config.Organisation organisation) {
        this.currentUser = currentUser;
        this.cars = cars;
        this.organisation = organisation;
    }

    /** Shown in the header and on the sign-in page; set with IAMS_ORG_NAME. */
    @ModelAttribute("organisationName")
    public String organisationName() {
        return organisation.getName();
    }

    /** Number of NCs waiting for the signed-in person, shown as a badge in the menu. */
    @ModelAttribute("myActionCount")
    public Long myActionCount() {
        return currentUser.employee().map(cars::countWaitingFor).orElse(null);
    }

    @ModelAttribute("nav")
    public Map<Permission.Group, List<Permission>> nav() {
        Map<Permission.Group, List<Permission>> nav = new EnumMap<>(Permission.Group.class);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return nav;
        }
        List<String> granted = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        for (Permission p : Permission.values()) {
            if (granted.contains(p.getAuthority())) {
                nav.computeIfAbsent(p.getGroup(), g -> new ArrayList<>()).add(p);
            }
        }
        return nav;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    @ModelAttribute("displayName")
    public String displayName() {
        return currentUser.principal().map(IamsPrincipal::getDisplayName).orElse(null);
    }
}
