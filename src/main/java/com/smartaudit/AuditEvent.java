package com.smartaudit;

import java.time.Instant;

/**
 * Immutable record describing one audited method invocation.
 *
 * @param timestamp    moment the invocation started, UTC
 * @param className    fully qualified declaring class name
 * @param methodName   method name
 * @param operation    logical operation name ({@code @Audit#value()} when set, else {@code className#methodName})
 * @param actor        who performed the call: user email ({@code USER}) or OAuth2 client id ({@code CLIENT}),
 *                     or {@code null} when unauthenticated/anonymous or no resolver is available
 * @param actorType    {@link AuditActorType#USER} or {@link AuditActorType#CLIENT}, {@code null} when {@code actor} is null
 * @param status       {@link AuditStatus#SUCCESS} or {@link AuditStatus#ERROR}
 * @param durationMs   elapsed wall-clock time in milliseconds
 * @param errorType    fully qualified exception class name, or {@code null} on success
 * @param errorMessage exception message (truncated to 2000 chars), or {@code null} on success
 * @param args         rendered method arguments, or {@code null} when {@code @Audit#logArgs()} is false
 * @param result       rendered return value, or {@code null} when {@code @Audit#logResult()} is false or status is ERROR
 */
public record AuditEvent(
        Instant timestamp,
        String className,
        String methodName,
        String operation,
        String actor,
        AuditActorType actorType,
        AuditStatus status,
        long durationMs,
        String errorType,
        String errorMessage,
        String args,
        String result
) {

    public boolean isSuccess() {
        return status == AuditStatus.SUCCESS;
    }

    public boolean isError() {
        return status == AuditStatus.ERROR;
    }
}
