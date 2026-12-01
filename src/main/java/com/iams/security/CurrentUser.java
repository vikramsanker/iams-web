package com.iams.security;

import com.iams.domain.AppUser;
import com.iams.domain.Employee;
import com.iams.repo.AppUserRepository;
import com.iams.repo.EmployeeRepository;
import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    private final AppUserRepository users;
    private final EmployeeRepository employees;

    public CurrentUser(AppUserRepository users, EmployeeRepository employees) {
        this.users = users;
        this.employees = employees;
    }

    public Optional<IamsPrincipal> principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof IamsPrincipal p) {
            return Optional.of(p);
        }
        return Optional.empty();
    }

    public AppUser user() {
        return principal().flatMap(p -> users.findById(p.getUserId()))
                .orElseThrow(() -> new IllegalStateException("No signed-in user"));
    }

    /** The employee record linked to the signed-in account, if any. */
    public Optional<Employee> employee() {
        return principal().map(IamsPrincipal::getEmployeeId).flatMap(employees::findById);
    }
}
