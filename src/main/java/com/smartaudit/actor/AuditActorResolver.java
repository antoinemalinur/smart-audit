package com.smartaudit.actor;

import com.smartaudit.AuditActor;

/**
 * Strategy interface resolving <em>who</em> is performing the audited call.
 *
 * <p>When Spring Security is on the classpath the autoconfiguration registers a
 * {@link SpringSecurityAuditActorResolver} by default. Provide your own bean of
 * this type to take over resolution entirely:
 * <pre>{@code
 * @Bean
 * AuditActorResolver auditActorResolver() {
 *     return () -> new AuditActor(MyContext.currentTenantUser(), AuditActorType.USER);
 * }
 * }</pre>
 *
 * <p>Implementations should return {@code null} when no actor can be determined
 * (unauthenticated or anonymous call). The aspect suppresses any exception thrown
 * here and records the event without an actor.
 */
@FunctionalInterface
public interface AuditActorResolver {

    /** @return the current actor, or {@code null} when unknown or anonymous. */
    AuditActor resolve();
}
