package com.iams.security;

import com.iams.repo.AppUserRepository;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Locks an account for a while after repeated wrong passwords, to slow down password guessing. */
@Component
public class LoginAttemptListener {

    private final AppUserRepository users;
    private final int maxAttempts;
    private final Duration lockDuration;

    public LoginAttemptListener(AppUserRepository users,
                                @Value("${iams.security.max-failed-logins:5}") int maxAttempts,
                                @Value("${iams.security.lock-minutes:15}") long lockMinutes) {
        this.users = users;
        this.maxAttempts = maxAttempts;
        this.lockDuration = Duration.ofMinutes(lockMinutes);
    }

    @EventListener
    @Transactional
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        users.findByUsername(event.getAuthentication().getName()).ifPresent(user -> {
            int attempts = user.getFailedAttempts() + 1;
            if (attempts >= maxAttempts) {
                user.setLockedUntil(Instant.now().plus(lockDuration));
                attempts = 0;
            }
            user.setFailedAttempts(attempts);
        });
    }

    @EventListener
    @Transactional
    public void onSuccess(AuthenticationSuccessEvent event) {
        users.findByUsername(event.getAuthentication().getName()).ifPresent(user -> {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            user.setLastLoginAt(Instant.now());
        });
    }
}
