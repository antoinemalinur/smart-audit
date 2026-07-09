package com.smartaudit.publisher;

import com.smartaudit.AuditEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default {@link AuditEventPublisher}: logs one line per event on the
 * {@code com.smartaudit.Audit} logger.
 *
 * <ul>
 *   <li>Successful invocations are logged at {@code INFO}.</li>
 *   <li>Errored invocations are logged at {@code WARN}.</li>
 * </ul>
 */
public class Slf4jAuditEventPublisher implements AuditEventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger("com.smartaudit.Audit");

    @Override
    public void publish(AuditEvent event) {
        if (event == null) {
            return;
        }
        if (event.isError()) {
            LOG.warn(
                    "audit op={} class={} method={} status={} durationMs={} errorType={} errorMessage=\"{}\"{}",
                    event.operation(),
                    event.className(),
                    event.methodName(),
                    event.status(),
                    event.durationMs(),
                    event.errorType(),
                    nullToEmpty(event.errorMessage()),
                    suffix(event)
            );
        } else {
            LOG.info(
                    "audit op={} class={} method={} status={} durationMs={}{}",
                    event.operation(),
                    event.className(),
                    event.methodName(),
                    event.status(),
                    event.durationMs(),
                    suffix(event)
            );
        }
    }

    private static String suffix(AuditEvent event) {
        StringBuilder sb = new StringBuilder();
        if (event.actor() != null) {
            sb.append(" actor=").append(event.actor())
              .append(" actorType=").append(event.actorType());
        }
        if (event.args() != null) {
            sb.append(" args=").append(event.args());
        }
        if (event.result() != null) {
            sb.append(" result=").append(event.result());
        }
        return sb.toString();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
