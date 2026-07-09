package com.smartaudit.aspect;

import com.smartaudit.AuditActor;
import com.smartaudit.AuditActorType;
import com.smartaudit.AuditApplicationEvent;
import com.smartaudit.AuditEvent;
import com.smartaudit.AuditStatus;
import com.smartaudit.actor.AuditActorResolver;
import com.smartaudit.annotation.Audit;
import com.smartaudit.publisher.AuditEventPublisher;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.annotation.AnnotationUtils;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;

/**
 * Core {@link Audit} interceptor. Wraps every invocation of an annotated
 * method (or every method on a class annotated at type level) with timing
 * and outcome capture, then publishes an {@link AuditEvent}.
 *
 * <p>Original exceptions are always rethrown unchanged; the aspect never
 * swallows business errors.
 */
@Aspect
public class AuditAspect {

    private static final Logger LOG = LoggerFactory.getLogger(AuditAspect.class);

    static final int MAX_STRING_LENGTH = 2_000;

    private final AuditEventPublisher publisher;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final AuditActorResolver actorResolver;

    public AuditAspect(
            AuditEventPublisher publisher,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        this(publisher, applicationEventPublisher, null);
    }

    public AuditAspect(
            AuditEventPublisher publisher,
            ApplicationEventPublisher applicationEventPublisher,
            AuditActorResolver actorResolver
    ) {
        this.publisher = publisher;
        this.applicationEventPublisher = applicationEventPublisher;
        this.actorResolver = actorResolver;
    }

    @Around("@within(com.smartaudit.annotation.Audit) || @annotation(com.smartaudit.annotation.Audit)")
    public Object audit(ProceedingJoinPoint pjp) throws Throwable {
        Audit audit = resolveAnnotation(pjp);
        if (audit == null) {
            return pjp.proceed();
        }

        MethodSignature signature = (MethodSignature) pjp.getSignature();
        String className = signature.getDeclaringType().getName();
        String methodName = signature.getName();
        String operation = audit.value().isEmpty() ? className + "#" + methodName : audit.value();
        String renderedArgs = audit.logArgs() ? renderArgs(pjp.getArgs()) : null;

        AuditActor actor = currentActor();
        String actorId = actor != null ? actor.id() : null;
        AuditActorType actorType = actor != null ? actor.type() : null;

        Instant startedAt = Instant.now();
        long startNanos = System.nanoTime();

        try {
            Object result = pjp.proceed();
            long durationMs = elapsedMillis(startNanos);
            String renderedResult = audit.logResult() ? renderValue(result) : null;
            dispatch(new AuditEvent(
                    startedAt,
                    className,
                    methodName,
                    operation,
                    actorId,
                    actorType,
                    AuditStatus.SUCCESS,
                    durationMs,
                    null,
                    null,
                    renderedArgs,
                    renderedResult
            ));
            return result;
        } catch (Throwable ex) {
            long durationMs = elapsedMillis(startNanos);
            dispatch(new AuditEvent(
                    startedAt,
                    className,
                    methodName,
                    operation,
                    actorId,
                    actorType,
                    AuditStatus.ERROR,
                    durationMs,
                    ex.getClass().getName(),
                    truncate(ex.getMessage()),
                    renderedArgs,
                    null
            ));
            throw ex;
        }
    }

    private Audit resolveAnnotation(ProceedingJoinPoint pjp) {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        Object target = pjp.getTarget();
        Class<?> targetClass = target != null ? AopUtils.getTargetClass(target) : signature.getDeclaringType();
        Method method = AopUtils.getMostSpecificMethod(signature.getMethod(), targetClass);

        Audit onMethod = AnnotationUtils.findAnnotation(method, Audit.class);
        if (onMethod != null) {
            return onMethod;
        }
        return AnnotationUtils.findAnnotation(targetClass, Audit.class);
    }

    private AuditActor currentActor() {
        if (actorResolver == null) {
            return null;
        }
        try {
            return actorResolver.resolve();
        } catch (RuntimeException e) {
            LOG.debug("AuditActorResolver.resolve threw; actor omitted", e);
            return null;
        }
    }

    private void dispatch(AuditEvent event) {
        if (publisher != null) {
            try {
                publisher.publish(event);
            } catch (Exception e) {
                LOG.debug("AuditEventPublisher.publish threw; suppressed", e);
            }
        }
        if (applicationEventPublisher != null) {
            try {
                applicationEventPublisher.publishEvent(new AuditApplicationEvent(this, event));
            } catch (Exception e) {
                LOG.debug("ApplicationEventPublisher.publishEvent threw; suppressed", e);
            }
        }
    }

    private static long elapsedMillis(long startNanos) {
        long delta = System.nanoTime() - startNanos;
        return delta / 1_000_000L;
    }

    private static String renderArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        try {
            return truncate(Arrays.toString(args));
        } catch (RuntimeException e) {
            return "[unserializable]";
        }
    }

    private static String renderValue(Object value) {
        try {
            return truncate(String.valueOf(value));
        } catch (RuntimeException e) {
            return "[unserializable]";
        }
    }

    private static String truncate(String s) {
        if (s == null) {
            return null;
        }
        if (s.length() <= MAX_STRING_LENGTH) {
            return s;
        }
        return s.substring(0, MAX_STRING_LENGTH) + "...";
    }
}
