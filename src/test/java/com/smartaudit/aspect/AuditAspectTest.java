package com.smartaudit.aspect;

import com.smartaudit.AuditActor;
import com.smartaudit.AuditActorType;
import com.smartaudit.AuditApplicationEvent;
import com.smartaudit.AuditEvent;
import com.smartaudit.AuditStatus;
import com.smartaudit.actor.AuditActorResolver;
import com.smartaudit.annotation.Audit;
import com.smartaudit.publisher.AuditEventPublisher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.context.ApplicationEventPublisher;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditAspectTest {

    private RecordingPublisher publisher;
    private RecordingApplicationEventPublisher appEventPublisher;

    @BeforeEach
    void setUp() {
        publisher = new RecordingPublisher();
        appEventPublisher = new RecordingApplicationEventPublisher();
    }

    @AfterEach
    void tearDown() {
        publisher.events.clear();
        appEventPublisher.events.clear();
    }

    @Test
    void methodLevelAudit_success_recordsAllRequiredFields() {
        AuditedService proxy = proxy(new AuditedService());

        String result = proxy.greet("world");

        assertThat(result).isEqualTo("hello world");
        AuditEvent e = publisher.onlyEvent();
        assertThat(e.className()).isEqualTo(AuditedService.class.getName());
        assertThat(e.methodName()).isEqualTo("greet");
        assertThat(e.operation()).isEqualTo(AuditedService.class.getName() + "#greet");
        assertThat(e.status()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(e.durationMs()).isGreaterThanOrEqualTo(0);
        assertThat(e.errorType()).isNull();
        assertThat(e.errorMessage()).isNull();
        assertThat(e.args()).isNull();
        assertThat(e.result()).isNull();
        assertThat(e.timestamp()).isNotNull();
    }

    @Test
    void methodLevelAudit_exception_recordsErrorAndRethrowsOriginal() {
        AuditedService proxy = proxy(new AuditedService());

        assertThatThrownBy(proxy::boom)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("nope");

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.status()).isEqualTo(AuditStatus.ERROR);
        assertThat(e.errorType()).isEqualTo(IllegalStateException.class.getName());
        assertThat(e.errorMessage()).isEqualTo("nope");
        assertThat(e.durationMs()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void checkedExceptionIsRethrownUnchanged() {
        AuditedService proxy = proxy(new AuditedService());

        assertThatThrownBy(proxy::throwsChecked)
                .isInstanceOf(java.io.IOException.class)
                .hasMessage("io fail");

        assertThat(publisher.onlyEvent().status()).isEqualTo(AuditStatus.ERROR);
    }

    @Test
    void customOperationName_isRecordedOnEvent() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.withCustomName();

        assertThat(publisher.onlyEvent().operation()).isEqualTo("custom.operation");
    }

    @Test
    void logArgs_recordsArgsRendering() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.echoWithArgs("alice", 42);

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.args()).isEqualTo("[alice, 42]");
    }

    @Test
    void logArgs_onEmptyArgList_rendersEmptyArray() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.noArgsWithLogArgs();

        assertThat(publisher.onlyEvent().args()).isEqualTo("[]");
    }

    @Test
    void logResult_recordsReturnValue() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.loggedResult();

        assertThat(publisher.onlyEvent().result()).isEqualTo("42");
    }

    @Test
    void classLevelAudit_interceptsEveryPublicMethod() {
        ClassLevelService proxy = proxy(new ClassLevelService());

        proxy.alpha();
        proxy.beta();

        assertThat(publisher.events).hasSize(2);
        assertThat(publisher.events)
                .extracting(AuditEvent::methodName)
                .containsExactlyInAnyOrder("alpha", "beta");
    }

    @Test
    void classLevelAudit_overriddenByMethodLevelAnnotation() {
        ClassLevelService proxy = proxy(new ClassLevelService());

        proxy.gamma();

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.operation()).isEqualTo("gamma.custom");
    }

    @Test
    void plainMethod_withoutAudit_notIntercepted() {
        PlainService proxy = proxy(new PlainService());

        proxy.ping();

        assertThat(publisher.events).isEmpty();
        assertThat(appEventPublisher.events).isEmpty();
    }

    @Test
    void applicationEventIsPublishedAlongsideDirectPublisher() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.greet("x");

        assertThat(appEventPublisher.events).hasSize(1);
        AuditApplicationEvent appEvent = appEventPublisher.events.get(0);
        assertThat(appEvent.getAuditEvent().status()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(appEvent.getSource()).isInstanceOf(AuditAspect.class);
    }

    @Test
    void publisherThrowing_doesNotBreakBusinessCall() {
        AuditEventPublisher throwing = event -> {
            throw new RuntimeException("publisher down");
        };
        AuditAspect aspect = new AuditAspect(throwing, appEventPublisher);
        AspectJProxyFactory factory = new AspectJProxyFactory(new AuditedService());
        factory.setProxyTargetClass(true);
        factory.addAspect(aspect);
        AuditedService proxy = factory.getProxy();

        String result = proxy.greet("resilient");

        assertThat(result).isEqualTo("hello resilient");
        assertThat(appEventPublisher.events).hasSize(1);
    }

    @Test
    void durationReflectsElapsedWorkAndTimestampIsRecorded() throws Exception {
        AuditedService proxy = proxy(new AuditedService());

        long before = System.currentTimeMillis();
        proxy.slow();
        long after = System.currentTimeMillis();

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.durationMs()).isBetween(20L, (after - before) + 100);
        assertThat(e.timestamp().toEpochMilli()).isBetween(before - 10, after + 10);
    }

    @Test
    void longErrorMessageIsTruncated() {
        AuditedService proxy = proxy(new AuditedService());

        assertThatThrownBy(proxy::throwsLongMessage)
                .isInstanceOf(RuntimeException.class);

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.errorMessage())
                .hasSize(AuditAspect.MAX_STRING_LENGTH + "...".length())
                .endsWith("...");
    }

    @Test
    void logArgs_withSensitiveObject_returnsRenderedString() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.echoMap(Map.of("user", "alice", "password", "top-secret"));

        assertThat(publisher.onlyEvent().args()).contains("alice");
    }

    @Test
    void actorFromResolverIsRecordedOnSuccessAndError() {
        AuditActorResolver resolver = () -> new AuditActor("alice@example.com", AuditActorType.USER);
        AuditedService proxy = proxy(new AuditedService(), resolver);

        proxy.greet("x");
        assertThatThrownBy(proxy::boom).isInstanceOf(IllegalStateException.class);

        assertThat(publisher.events).hasSize(2);
        assertThat(publisher.events)
                .allSatisfy(e -> {
                    assertThat(e.actor()).isEqualTo("alice@example.com");
                    assertThat(e.actorType()).isEqualTo(AuditActorType.USER);
                });
    }

    @Test
    void clientActorFromResolverIsRecorded() {
        AuditActorResolver resolver = () -> new AuditActor("billing-service", AuditActorType.CLIENT);
        AuditedService proxy = proxy(new AuditedService(), resolver);

        proxy.greet("x");

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.actor()).isEqualTo("billing-service");
        assertThat(e.actorType()).isEqualTo(AuditActorType.CLIENT);
    }

    @Test
    void withoutResolver_actorIsNull() {
        AuditedService proxy = proxy(new AuditedService());

        proxy.greet("x");

        AuditEvent e = publisher.onlyEvent();
        assertThat(e.actor()).isNull();
        assertThat(e.actorType()).isNull();
    }

    @Test
    void throwingResolver_doesNotBreakBusinessCallAndOmitsActor() {
        AuditActorResolver resolver = () -> {
            throw new RuntimeException("security context unavailable");
        };
        AuditedService proxy = proxy(new AuditedService(), resolver);

        String result = proxy.greet("resilient");

        assertThat(result).isEqualTo("hello resilient");
        AuditEvent e = publisher.onlyEvent();
        assertThat(e.actor()).isNull();
        assertThat(e.actorType()).isNull();
    }

    // ------ helpers

    private <T> T proxy(T target) {
        return proxy(target, null);
    }

    private <T> T proxy(T target, AuditActorResolver actorResolver) {
        AuditAspect aspect = new AuditAspect(publisher, appEventPublisher, actorResolver);
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAspect(aspect);
        return factory.getProxy();
    }

    static class RecordingPublisher implements AuditEventPublisher {
        final List<AuditEvent> events = new ArrayList<>();

        @Override
        public void publish(AuditEvent event) {
            events.add(event);
        }

        AuditEvent onlyEvent() {
            assertThat(events).hasSize(1);
            return events.get(0);
        }
    }

    static class RecordingApplicationEventPublisher implements ApplicationEventPublisher {
        final List<AuditApplicationEvent> events = new ArrayList<>();

        @Override
        public void publishEvent(Object event) {
            if (event instanceof AuditApplicationEvent aae) {
                events.add(aae);
            }
        }
    }

    public static class AuditedService {

        @Audit
        public String greet(String who) {
            return "hello " + who;
        }

        @Audit
        public void boom() {
            throw new IllegalStateException("nope");
        }

        @Audit
        public void throwsChecked() throws java.io.IOException {
            throw new java.io.IOException("io fail");
        }

        @Audit("custom.operation")
        public void withCustomName() {
        }

        @Audit(logArgs = true)
        public String echoWithArgs(String name, int count) {
            return name + count;
        }

        @Audit(logArgs = true)
        public String echoMap(Map<String, String> body) {
            return body.toString();
        }

        @Audit(logArgs = true)
        public void noArgsWithLogArgs() {
        }

        @Audit(logResult = true)
        public int loggedResult() {
            return 42;
        }

        @Audit
        public void slow() throws InterruptedException {
            TimeUnit.MILLISECONDS.sleep(30);
        }

        @Audit
        public void throwsLongMessage() {
            throw new RuntimeException("x".repeat(AuditAspect.MAX_STRING_LENGTH + 500));
        }
    }

    @Audit
    public static class ClassLevelService {

        public String alpha() {
            return "a";
        }

        public String beta() {
            return "b";
        }

        @Audit("gamma.custom")
        public String gamma() {
            return "g";
        }
    }

    public static class PlainService {
        public String ping() {
            return "pong";
        }
    }
}
