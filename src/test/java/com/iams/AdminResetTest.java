package com.iams;

import static org.assertj.core.api.Assertions.assertThat;

import com.iams.domain.AppUser;
import com.iams.repo.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

/** The emergency reset gives the admin account a known, temporary password at start-up. */
@SpringBootTest(properties = "iams.admin.reset-password=Recovered-Pass-77")
@ActiveProfiles("test")
class AdminResetTest {

    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;

    @Test
    void resetPasswordIsApplied() {
        AppUser admin = users.findByUsername("admin").orElseThrow();
        assertThat(encoder.matches("Recovered-Pass-77", admin.getPasswordHash())).isTrue();
        assertThat(admin.isMustChangePassword()).isTrue();
        assertThat(admin.getRole().getName()).isEqualTo("Administrator");
    }
}
