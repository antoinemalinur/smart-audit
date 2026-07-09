package com.smartaudit.publisher;

import com.smartaudit.AuditEvent;

/**
 * Strategy interface for delivering {@link AuditEvent}s.
 *
 * <p>The autoconfiguration registers a {@link Slf4jAuditEventPublisher} by default.
 * Provide your own bean of this type to replace the default behaviour:
 * <pre>{@code
 * @Bean
 * AuditEventPublisher auditEventPublisher() {
 *     return event -> // forward to Kafka, Elasticsearch, a datastore, ...
 * }
 * }</pre>
 *
 * <p>Implementations <strong>must not throw</strong>. The aspect defensively
 * swallows any exception thrown here to avoid impacting the business flow,
 * but a throwing implementation still costs a log line per call.
 */
@FunctionalInterface
public interface AuditEventPublisher {

    void publish(AuditEvent event);
}
