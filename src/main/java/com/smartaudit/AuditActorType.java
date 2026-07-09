package com.smartaudit;

/** Kind of principal on whose behalf an audited method was invoked. */
public enum AuditActorType {

    /**
     * A human end-user. The actor id is the {@code email} claim of the token
     * when present, otherwise the authentication's principal name.
     */
    USER,

    /**
     * A machine client (e.g. OAuth2 {@code client_credentials}). The actor id
     * is the OAuth2 client id ({@code client_id}, {@code azp} or {@code cid} claim).
     */
    CLIENT
}
