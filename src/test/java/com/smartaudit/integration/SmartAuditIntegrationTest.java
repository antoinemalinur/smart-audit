package com.smartaudit.integration;

import com.smartaudit.AuditActorType;
import com.smartaudit.AuditApplicationEvent;
import com.smartaudit.AuditEvent;
import com.smartaudit.AuditStatus;
import com.smartaudit.annotation.Audit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration smoke test proving plug-and-play: booting a minimal Spring Boot
 * app with nothing but smart-audit on the classpath is enough for
 * {@code @Audit} to take effect.
 */
@SpringBootTest(classes = SmartAuditIntegrationTest.DemoApp.class)
class SmartAuditIntegrationTest {

    @Autowired
    private DemoService demoService;

    @Autowired
    private RecordingListener listener;

    @BeforeEach
    void reset() {
        listener.events.clear();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void applicationEventIsPublishedOnSuccess() {
        String result = demoService.greet("plug-and-play");

        assertThat(result).isEqualTo("hi plug-and-play");
        assertThat(listener.events).hasSize(1);
        AuditEvent e = listener.events.get(0);
        assertThat(e.status()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(e.methodName()).isEqualTo("greet");
        assertThat(e.className()).isEqualTo(DemoService.class.getName());
    }

    @Test
    void applicationEventIsPublishedOnErrorAndExceptionRethrown() {
        assertThatThrownBy(() -> demoService.explode())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kaboom");

        assertThat(listener.events).hasSize(1);
        AuditEvent e = listener.events.get(0);
        assertThat(e.status()).isEqualTo(AuditStatus.ERROR);
        assertThat(e.errorType()).isEqualTo(IllegalStateException.class.getName());
        assertThat(e.errorMessage()).isEqualTo("kaboom");
    }

    @Test
    void userTokenWithEmail_actorIsEmail() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("email", "antoine@example.com")
                .claim("azp", "web-client")
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, org.springframework.security.core.authority.AuthorityUtils.createAuthorityList("SCOPE_test")));

        demoService.greet("secure");

        AuditEvent e = listener.events.get(0);
        assertThat(e.actor()).isEqualTo("antoine@example.com");
        assertThat(e.actorType()).isEqualTo(AuditActorType.USER);
    }

    @Test
    void clientCredentialsToken_actorIsClientId() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("client_id", "billing-service")
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, org.springframework.security.core.authority.AuthorityUtils.createAuthorityList("SCOPE_test")));

        demoService.greet("m2m");

        AuditEvent e = listener.events.get(0);
        assertThat(e.actor()).isEqualTo("billing-service");
        assertThat(e.actorType()).isEqualTo(AuditActorType.CLIENT);
    }

    @Test
    void unauthenticatedCall_actorIsNull() {
        demoService.greet("nobody");

        AuditEvent e = listener.events.get(0);
        assertThat(e.actor()).isNull();
        assertThat(e.actorType()).isNull();
    }

    @SpringBootApplication
    @Import({ DemoService.class, RecordingListener.class })
    static class DemoApp {
    }

    @Service
    static class DemoService {

        @Audit
        public String greet(String name) {
            return "hi " + name;
        }

        @Audit
        public void explode() {
            throw new IllegalStateException("kaboom");
        }
    }

    @Component
    static class RecordingListener {
        final List<AuditEvent> events = new ArrayList<>();

        @EventListener
        public void on(AuditApplicationEvent ev) {
            events.add(ev.getAuditEvent());
        }
    }
}
