package com.smartaudit.actor;

import com.smartaudit.AuditActor;
import com.smartaudit.AuditActorType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.authentication.AbstractOAuth2TokenAuthenticationToken;
import org.springframework.util.ClassUtils;

import java.util.Map;

/**
 * Default {@link AuditActorResolver} backed by the Spring Security
 * {@link SecurityContextHolder}. Resolution rules, in order:
 *
 * <ol>
 *   <li>No authentication, unauthenticated, or anonymous → {@code null}.</li>
 *   <li>Token carries an {@code email} or {@code mail} claim (user /
 *       implicit-flow token) → {@link AuditActorType#USER} with the email
 *       as id.</li>
 *   <li>Otherwise a {@code client_id}, {@code azp} or {@code cid} claim
 *       (client-credentials token) → {@link AuditActorType#CLIENT} with the
 *       client id as id.</li>
 *   <li>Otherwise the authentication's name (e.g. form-login / basic-auth
 *       username, JWT subject) → {@link AuditActorType#USER}.</li>
 * </ol>
 *
 * <p>Token claims are read from {@code AbstractOAuth2TokenAuthenticationToken}
 * (JWT and opaque resource-server tokens) and from
 * {@code OAuth2AuthenticatedPrincipal} principals (OAuth2/OIDC login). Both are
 * looked up defensively so this class also works when only
 * {@code spring-security-core} is present.
 */
public class SpringSecurityAuditActorResolver implements AuditActorResolver {

    private static final String[] EMAIL_CLAIMS = {"email", "mail"};
    private static final String[] CLIENT_ID_CLAIMS = {"client_id", "azp", "cid"};

    private static final boolean RESOURCE_SERVER_PRESENT = ClassUtils.isPresent(
            "org.springframework.security.oauth2.server.resource.authentication.AbstractOAuth2TokenAuthenticationToken",
            SpringSecurityAuditActorResolver.class.getClassLoader());

    private static final boolean OAUTH2_CORE_PRESENT = ClassUtils.isPresent(
            "org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal",
            SpringSecurityAuditActorResolver.class.getClassLoader());

    @Override
    public AuditActor resolve() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }

        Map<String, Object> claims = tokenClaims(authentication);
        if (claims != null) {
            AuditActor fromClaims = fromClaims(claims);
            if (fromClaims != null) {
                return fromClaims;
            }
        }

        String name = authentication.getName();
        return (name == null || name.isBlank()) ? null : new AuditActor(name, AuditActorType.USER);
    }

    private static AuditActor fromClaims(Map<String, Object> claims) {
        for (String claim : EMAIL_CLAIMS) {
            if (claims.get(claim) instanceof String email && !email.isBlank()) {
                return new AuditActor(email, AuditActorType.USER);
            }
        }
        for (String claim : CLIENT_ID_CLAIMS) {
            if (claims.get(claim) instanceof String clientId && !clientId.isBlank()) {
                return new AuditActor(clientId, AuditActorType.CLIENT);
            }
        }
        return null;
    }

    private static Map<String, Object> tokenClaims(Authentication authentication) {
        if (RESOURCE_SERVER_PRESENT) {
            Map<String, Object> claims = ResourceServerClaims.of(authentication);
            if (claims != null) {
                return claims;
            }
        }
        if (OAUTH2_CORE_PRESENT) {
            Map<String, Object> claims = PrincipalAttributes.of(authentication);
            if (claims != null) {
                return claims;
            }
        }
        return null;
    }

    /** Nested holder so the resource-server types are only linked when the jar is present. */
    private static final class ResourceServerClaims {
        static Map<String, Object> of(Authentication authentication) {
            if (authentication instanceof AbstractOAuth2TokenAuthenticationToken<?> token) {
                return token.getTokenAttributes();
            }
            return null;
        }
    }

    /** Nested holder so the oauth2-core types are only linked when the jar is present. */
    private static final class PrincipalAttributes {
        static Map<String, Object> of(Authentication authentication) {
            if (authentication.getPrincipal() instanceof OAuth2AuthenticatedPrincipal principal) {
                return principal.getAttributes();
            }
            return null;
        }
    }
}
