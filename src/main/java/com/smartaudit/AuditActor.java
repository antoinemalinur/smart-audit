package com.smartaudit;

/**
 * Identity resolved for one audited invocation.
 *
 * @param id   user email for {@link AuditActorType#USER} (or principal name as a
 *             fallback), OAuth2 client id for {@link AuditActorType#CLIENT}; never null
 * @param type kind of principal
 */
public record AuditActor(String id, AuditActorType type) {
}
