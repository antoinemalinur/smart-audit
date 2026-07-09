package com.smartaudit.publisher;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.smartaudit.AuditActorType;
import com.smartaudit.AuditEvent;
import com.smartaudit.AuditStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class Slf4jAuditEventPublisherTest {

    private ListAppender<ILoggingEvent> appender;
    private Logger logger;

    @BeforeEach
    void setUp() {
        logger = (Logger) LoggerFactory.getLogger("com.smartaudit.Audit");
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        logger.setLevel(Level.INFO);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
    }

    @Test
    void successEventLoggedAtInfo() {
        new Slf4jAuditEventPublisher().publish(new AuditEvent(
                Instant.now(), "com.acme.Foo", "doIt", "op.doIt", null, null,
                AuditStatus.SUCCESS, 12, null, null, null, null
        ));

        assertThat(appender.list).hasSize(1);
        ILoggingEvent ev = appender.list.get(0);
        assertThat(ev.getLevel()).isEqualTo(Level.INFO);
        assertThat(ev.getFormattedMessage()).contains(
                "status=SUCCESS",
                "durationMs=12",
                "class=com.acme.Foo",
                "method=doIt",
                "op=op.doIt"
        );
    }

    @Test
    void errorEventLoggedAtWarn() {
        new Slf4jAuditEventPublisher().publish(new AuditEvent(
                Instant.now(), "com.acme.Foo", "doIt", "op.doIt", null, null,
                AuditStatus.ERROR, 7, "java.lang.IllegalStateException", "bad", null, null
        ));

        assertThat(appender.list).hasSize(1);
        ILoggingEvent ev = appender.list.get(0);
        assertThat(ev.getLevel()).isEqualTo(Level.WARN);
        assertThat(ev.getFormattedMessage()).contains(
                "status=ERROR",
                "errorType=java.lang.IllegalStateException",
                "errorMessage=\"bad\""
        );
    }

    @Test
    void nullEventIsNoop() {
        new Slf4jAuditEventPublisher().publish(null);

        assertThat(appender.list).isEmpty();
    }

    @Test
    void argsAndResultAppendedWhenPresent() {
        new Slf4jAuditEventPublisher().publish(new AuditEvent(
                Instant.now(), "c", "m", "m", null, null,
                AuditStatus.SUCCESS, 1, null, null, "[a, b]", "42"
        ));

        assertThat(appender.list.get(0).getFormattedMessage())
                .contains("args=[a, b]")
                .contains("result=42");
    }

    @Test
    void actorAppendedWhenPresent() {
        new Slf4jAuditEventPublisher().publish(new AuditEvent(
                Instant.now(), "c", "m", "m", "alice@example.com", AuditActorType.USER,
                AuditStatus.SUCCESS, 1, null, null, null, null
        ));

        assertThat(appender.list.get(0).getFormattedMessage())
                .contains("actor=alice@example.com")
                .contains("actorType=USER");
    }
}
