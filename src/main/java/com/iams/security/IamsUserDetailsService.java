package com.iams.security;

import com.iams.domain.AppUser;
import com.iams.domain.EmployeeStatus;
import com.iams.domain.Permission;
import com.iams.repo.AppUserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IamsUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;

    public IamsUserDetailsService(AppUserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        for (Permission p : user.getRole().getPermissions()) {
            authorities.add(new SimpleGrantedAuthority(p.getAuthority()));
        }

        // Same rule as the original app: only employees whose status is Active may sign in.
        boolean employeeActive = user.getEmployee() == null
                || user.getEmployee().getStatus() == EmployeeStatus.ACTIVE;
        boolean enabled = user.isEnabled() && employeeActive;
        boolean notLocked = user.getLockedUntil() == null || user.getLockedUntil().isBefore(Instant.now());

        Long employeeId = user.getEmployee() == null ? null : user.getEmployee().getId();
        String displayName = user.getEmployee() == null ? user.getUsername() : user.getEmployee().getFullName();

        return new IamsPrincipal(user.getUsername(), user.getPasswordHash(), enabled, notLocked,
                authorities, user.getId(), employeeId, displayName);
    }
}
