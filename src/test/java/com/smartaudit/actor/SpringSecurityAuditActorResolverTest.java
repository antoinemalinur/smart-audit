package com.smartaudit.actor;

import com.smartaudit.AuditActor;
import com.smartaudit.AuditActorType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SpringSecurityAuditActorResolverTest {

    private final SpringSecurityAuditActorResolver resolver = new SpringSecurityAuditActorResolver();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noAuthentication_returnsNull() {
        assertThat(resolver.resolve()).isNull();
    }

    @Test
    void anonymousAuthentication_returnsNull() {
        authenticate(new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(resolver.resolve()).isNull();
    }

    @Test
    void userTokenWithEmailClaim_resolvesEmailAsUser() {
        // implicit/user token: email wins even when a client id claim is also present
        authenticate(jwtAuth(Map.of("email", "alice@example.com", "azp", "web-client")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("alice@example.com", AuditActorType.USER));
    }

    @Test
    void userTokenWithMailClaim_resolvesMailAsUser() {
        // some IdPs use "mail" instead of "email"
        authenticate(jwtAuth(Map.of("mail", "alice@example.com", "azp", "web-client")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("alice@example.com", AuditActorType.USER));
    }

    @Test
    void userTokenWithBothEmailAndMailClaims_prefersEmail() {
        authenticate(jwtAuth(Map.of("email", "alice@example.com", "mail", "alice@other.com")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("alice@example.com", AuditActorType.USER));
    }

    @Test
    void clientCredentialsToken_resolvesClientId() {
        authenticate(jwtAuth(Map.of("client_id", "billing-service", "sub", "billing-service")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("billing-service", AuditActorType.CLIENT));
    }

    @Test
    void tokenWithoutEmail_fallsBackToAzpClaimAsClientId() {
        authenticate(jwtAuth(Map.of("azp", "batch-client")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("batch-client", AuditActorType.CLIENT));
    }

    @Test
    void tokenWithoutEmail_fallsBackToCidClaimAsClientId() {
        authenticate(jwtAuth(Map.of("cid", "okta-client")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("okta-client", AuditActorType.CLIENT));
    }

    @Test
    void tokenWithNeitherEmailNorClientClaims_fallsBackToSubjectAsUser() {
        authenticate(jwtAuth(Map.of("sub", "raw-subject")));

        assertThat(resolver.resolve())
                .isEqualTo(new AuditActor("raw-subject", AuditActorType.USER));
    }

    @Test
    void usernamePasswordAuthentication_resolvesUsernameAsUser() {
        authenticate(new UsernamePasswordAuthenticationToken(
                "bob", "n/a", AuthorityUtils.createAuthorityList("ROLE_USER")));

        assertThat(resolver.resolve()).isEqualTo(new AuditActor("bob", AuditActorType.USER));
    }

    private static JwtAuthenticationToken jwtAuth(Map<String, Object> claims) {
        Jwt.Builder jwt = Jwt.withTokenValue("token").header("alg", "none");
        claims.forEach(jwt::claim);
        // authorities-bearing constructor marks the token authenticated, as the
        // resource-server BearerTokenAuthenticationFilter does after validation
        return new JwtAuthenticationToken(jwt.build(), AuthorityUtils.createAuthorityList("SCOPE_test"));
    }

    private static void authenticate(Authentication authentication) {
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
