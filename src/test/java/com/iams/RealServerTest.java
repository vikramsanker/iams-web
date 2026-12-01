package com.iams;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

/**
 * Starts the real web server, as a browser sees it. A first visit must not put ";jsessionid=" into
 * links (Spring Security rejects such URLs, so styles and the sign-in form would fail), and the
 * stylesheet and script must load.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RealServerTest {

    @Autowired TestRestTemplate http;

    @Test
    void firstVisitLoadsStylesAndScript() {
        ResponseEntity<String> login = http.getForEntity("/login", String.class);
        assertThat(login.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(login.getBody()).contains("/css/app.css").doesNotContain("jsessionid");

        ResponseEntity<String> css = http.getForEntity("/css/app.css", String.class);
        assertThat(css.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(css.getHeaders().getContentType().toString()).startsWith("text/css");

        ResponseEntity<String> js = http.getForEntity("/js/app.js", String.class);
        assertThat(js.getStatusCode().is2xxSuccessful()).isTrue();
    }
}
