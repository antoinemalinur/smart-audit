package com.smartaudit;

/** Outcome of an audited method invocation. */
public enum AuditStatus {

    /** Method returned normally. */
    SUCCESS,

    /** Method threw an exception. The original exception is rethrown unchanged. */
    ERROR
}
