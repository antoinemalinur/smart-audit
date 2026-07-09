package com.smartaudit.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method (or every public method of a class) for audit logging.
 *
 * <p>Each invocation of an annotated method produces a {@link com.smartaudit.AuditEvent}
 * carrying:
 * <ul>
 *   <li>timestamp (UTC)</li>
 *   <li>declaring class and method name</li>
 *   <li>execution status: {@code SUCCESS} or {@code ERROR}</li>
 *   <li>execution duration in milliseconds</li>
 *   <li>on exception: the exception type and message</li>
 * </ul>
 *
 * <p>The original exception is always rethrown unchanged; the aspect never swallows
 * business errors.
 *
 * <p>The event is handed to the {@link com.smartaudit.publisher.AuditEventPublisher}
 * bean (default: SLF4J logger) and also published as a Spring
 * {@link com.smartaudit.AuditApplicationEvent} so {@code @EventListener} hooks can
 * observe it.
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * @Service
 * class PaymentService {
 *     @Audit
 *     public Receipt charge(Order order) { ... }
 * }
 * }</pre>
 *
 * <p>Or at class level to audit every public method:
 * <pre>{@code
 * @Audit
 * @Service
 * class BillingService { ... }
 * }</pre>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Audit {

    /**
     * Optional logical operation name recorded on the event. When empty (the
     * default) the aspect uses {@code ClassName#methodName}.
     */
    String value() default "";

    /**
     * When {@code true}, a compact {@code Arrays.toString}-style rendering of the
     * method arguments is attached to the event (truncated to 2000 chars).
     *
     * <p>Default is {@code false} so sensitive payloads are never captured by
     * accident.
     */
    boolean logArgs() default false;

    /**
     * When {@code true}, a compact {@code String.valueOf} rendering of the return
     * value is attached to the event on success (truncated to 2000 chars).
     *
     * <p>Default is {@code false}.
     */
    boolean logResult() default false;
}
