package com.iams.security;

import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** The logged-in user, with the ids the application needs to look up its own records. */
public class IamsPrincipal extends User {
    private final Long userId;
    private final Long employeeId;
    private final String displayName;

    public IamsPrincipal(String username, String passwordHash, boolean enabled, boolean accountNonLocked,
                         Collection<? extends GrantedAuthority> authorities,
                         Long userId, Long employeeId, String displayName) {
        super(username, passwordHash, enabled, true, true, accountNonLocked, authorities);
        this.userId = userId;
        this.employeeId = employeeId;
        this.displayName = displayName;
    }

    public Long getUserId() { return userId; }
    public Long getEmployeeId() { return employeeId; }
    public String getDisplayName() { return displayName; }
}
