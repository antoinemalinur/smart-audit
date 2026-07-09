package com.smartaudit;

import org.springframework.context.ApplicationEvent;

/**
 * Spring {@link ApplicationEvent} fired by the aspect after each audited
 * invocation completes (success or error).
 *
 * <p>Register an {@code @EventListener} to consume audit events without
 * replacing the default publisher:
 * <pre>{@code
 * @Component
 * class AuditSink {
 *     @EventListener
 *     public void on(AuditApplicationEvent e) {
 *         // persist e.getAuditEvent(), forward to Kafka, etc.
 *     }
 * }
 * }</pre>
 */
public class AuditApplicationEvent extends ApplicationEvent {

    private final AuditEvent auditEvent;

    public AuditApplicationEvent(Object source, AuditEvent auditEvent) {
        super(source);
        this.auditEvent = auditEvent;
    }

    public AuditEvent getAuditEvent() {
        return auditEvent;
    }
}
