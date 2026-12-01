package com.iams.security;

import com.iams.domain.AppRole;
import com.iams.domain.AppUser;
import com.iams.domain.Permission;
import com.iams.repo.AppRoleRepository;
import com.iams.repo.AppUserRepository;
import java.util.EnumSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Makes sure the Administrator role holds every permission and, on an empty database, creates the
 * first account. There is no built-in password: it comes from configuration or is generated once.
 */
@Component
@Order(1)
public class AdminBootstrap implements ApplicationRunner {

    public static final String ADMIN_ROLE = "Administrator";
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AppRoleRepository roles;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final String adminUsername;
    private final String initialPassword;
    private final String resetPassword;

    public AdminBootstrap(AppRoleRepository roles, AppUserRepository users, PasswordEncoder encoder,
                          @Value("${iams.admin.username:admin}") String adminUsername,
                          @Value("${iams.admin.initial-password:}") String initialPassword,
                          @Value("${iams.admin.reset-password:}") String resetPassword) {
        this.roles = roles;
        this.users = users;
        this.encoder = encoder;
        this.adminUsername = adminUsername;
        this.initialPassword = initialPassword;
        this.resetPassword = resetPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppRole admin = roles.findByName(ADMIN_ROLE).orElseGet(() -> {
            AppRole r = new AppRole();
            r.setName(ADMIN_ROLE);
            return r;
        });
        admin.getPermissions().addAll(EnumSet.allOf(Permission.class));
        roles.save(admin);

        if (resetPassword != null && !resetPassword.isBlank()) {
            // Recovery when every administrator is locked out: set IAMS_RESET_ADMIN_PASSWORD, start once, then remove it.
            String problem = PasswordPolicy.check(adminUsername, resetPassword);
            if (problem != null) {
                log.error("iams.admin.reset-password ignored: {}", problem);
            } else {
                AppUser u = users.findByUsername(adminUsername).orElseGet(AppUser::new);
                u.setUsername(adminUsername);
                u.setRole(admin);
                u.setEnabled(true);
                u.setPasswordHash(encoder.encode(resetPassword));
                u.setMustChangePassword(true);
                u.setFailedAttempts(0);
                u.setLockedUntil(null);
                users.save(u);
                log.warn("Password of '{}' was reset from iams.admin.reset-password, and the account given the Administrator role. "
                        + "Remove that setting now.", adminUsername);
            }
        }

        if (users.count() == 0) {
            boolean generated = initialPassword == null || initialPassword.isBlank();
            String password = generated ? PasswordPolicy.generate() : initialPassword;
            AppUser user = new AppUser();
            user.setUsername(adminUsername);
            user.setRole(admin);
            user.setPasswordHash(encoder.encode(password));
            user.setMustChangePassword(true);
            users.save(user);
            if (generated) {
                log.warn("Created first account '{}' with one-time password: {}  (you must change it at first sign-in)",
                        adminUsername, password);
            } else {
                log.warn("Created first account '{}' using iams.admin.initial-password (must be changed at first sign-in)",
                        adminUsername);
            }
        }
    }
}
