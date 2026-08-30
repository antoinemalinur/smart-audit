# smart-audit

Zero-configuration Spring Boot library for method-level audit logging via an
`@Audit` annotation. Drop the dependency on your classpath and any method you
annotate is logged with timestamp, class, method, status, duration, and — on
failure — exception type and message. The original exception is always
rethrown unchanged.

- **Plug-and-play.** No properties, no beans, no wiring required.
- **Non-intrusive.** Business exceptions are rethrown as-is.
- **Extensible.** Replace the default publisher or subscribe to a Spring
  `ApplicationEvent` to forward events anywhere (Kafka, DB, Elasticsearch…).
- **Lean.** Depends only on Spring Boot autoconfigure, Spring AOP, AspectJ,
  SLF4J. No JPA, no Security, no HTTP required.

## Requirements

| smart-audit | Java | Spring Boot |
|-------------|------|-------------|
| 2.x         | 17+  | 4.0+ (tested with 4.0.8 and 4.1.1) |
| 1.x         | 17+  | 3.2+ (tested with 3.4) |

## Install

### Maven

```xml
<dependency>
    <groupId>io.github.antoinemalinur</groupId>
    <artifactId>smart-audit</artifactId>
    <version>2.0.0</version>
</dependency>
```

### Gradle

```kotlin
implementation("io.github.antoinemalinur:smart-audit:2.0.0")
```

That is all the configuration required. On a Spring Boot application start-up
the library's autoconfiguration registers the aspect and a default SLF4J
publisher.

## Quick start

```java
import com.smartaudit.annotation.Audit;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    @Audit
    public Receipt charge(Order order) {
        // ...
    }
}
```

Call the method and smart-audit produces log lines like:

```
INFO  com.smartaudit.Audit -- audit op=com.acme.PaymentService#charge class=com.acme.PaymentService method=charge status=SUCCESS durationMs=42 actor=alice@example.com actorType=USER
WARN  com.smartaudit.Audit -- audit op=com.acme.PaymentService#charge class=com.acme.PaymentService method=charge status=ERROR durationMs=38 errorType=java.lang.IllegalStateException errorMessage="card declined"
```

### Annotate a class to audit every public method

```java
@Audit
@Service
public class BillingService {
    public Invoice issue(Order o) { ... }
    public void cancel(String id) { ... }
}
```

A method-level `@Audit` overrides a class-level one (e.g. to set a custom
operation name).

### Custom operation name

```java
@Audit("payments.charge")
public Receipt charge(Order order) { ... }
```

### Include arguments or result (opt-in)

```java
@Audit(logArgs = true, logResult = true)
public Receipt charge(Order order) { ... }
```

> Both flags default to **false** so sensitive values are never captured by
> accident. Enable them only where you are sure the payload is safe to log.
> Rendered values are truncated to 2000 characters.

## Behavior

For every intercepted invocation the library builds an immutable
`AuditEvent`:

| Field          | Source                                                       |
|----------------|--------------------------------------------------------------|
| `timestamp`    | `Instant.now()` taken just before the method runs            |
| `className`    | FQCN of the declaring class                                  |
| `methodName`   | method name                                                  |
| `operation`    | `@Audit#value()` or `className#methodName`                   |
| `actor`        | who called: user email or OAuth2 client id (null if unknown) |
| `actorType`    | `USER` or `CLIENT` (null when `actor` is null)               |
| `status`       | `SUCCESS` when the method returns, `ERROR` when it throws    |
| `durationMs`   | elapsed wall-clock time measured with `System.nanoTime()`    |
| `errorType`    | FQCN of the thrown exception (null on success)               |
| `errorMessage` | `Throwable#getMessage()`, truncated to 2000 chars            |
| `args`         | `Arrays.toString` of args (only if `logArgs=true`)           |
| `result`       | `String.valueOf` of the return (only if `logResult=true`)    |

The event is dispatched to two sinks:

1. A bean of type `AuditEventPublisher` — by default
   `Slf4jAuditEventPublisher` which logs on the `com.smartaudit.Audit` logger
   (INFO on success, WARN on error).
2. The Spring `ApplicationEventPublisher`, wrapped as an
   `AuditApplicationEvent`. Any `@EventListener` in the application context
   can consume it.

> Exceptions thrown by sinks are swallowed so they can never affect the
> business flow.

## Dependency security

The 2.x release process runs OWASP Dependency-Check against compile, runtime,
and optional dependencies. Publication is blocked when a known vulnerability
has a CVSS score of 7.0 or higher, or when the advisory data cannot be updated.
Spring Security remains optional and the scanner itself is a build plugin: it
is never added to an application's runtime dependency graph.

This gate reflects advisories known when the scan runs. A vulnerability
published later, or a differently configured third-party scanner, can still
produce a new finding. Maintainers can reproduce the check with:

```bash
mvn -Psecurity-audit clean verify
```

## Actor tracking — who made the call

When **Spring Security** is on the classpath (it is never required), smart-audit
automatically resolves the caller identity from the `SecurityContextHolder` and
records it on every event — still zero configuration:

| Situation                                                    | `actor`               | `actorType` |
|--------------------------------------------------------------|-----------------------|-------------|
| Token carries an `email` claim (user / implicit-flow token)  | the email             | `USER`      |
| No email, but `client_id` / `azp` / `cid` claim (client credentials) | the client id  | `CLIENT`    |
| Other authenticated principal (form login, basic auth, JWT `sub`) | principal name   | `USER`      |
| Unauthenticated or anonymous                                 | `null`                | `null`      |

JWT resource-server tokens, opaque introspected tokens and OAuth2/OIDC login
principals are all supported. Without Spring Security the events simply carry
`actor=null` — nothing breaks.

To take over resolution entirely (custom header, tenant system, …), define your
own bean:

```java
@Bean
AuditActorResolver auditActorResolver() {
    return () -> new AuditActor(MyRequestContext.currentUser(), AuditActorType.USER);
}
```

## Extending

### Replace the default publisher

Define your own `AuditEventPublisher` bean to take over delivery:

```java
@Bean
AuditEventPublisher auditEventPublisher(KafkaTemplate<String, byte[]> kafka) {
    return event -> kafka.send("audit", serialize(event));
}
```

### Subscribe without replacing the default

Keep the default logger and attach a listener for side effects:

```java
@Component
class AuditSink {
    @EventListener
    public void on(AuditApplicationEvent e) {
        AuditEvent audit = e.getAuditEvent();
        // forward to Kafka, persist, ...
    }
}
```

### Disable entirely

```properties
smart-audit.enabled=false
```

## Troubleshooting

### `@Audit` does not seem to take effect

- Spring AOP only proxies **Spring-managed beans**. If the class is
  instantiated with `new` instead of being a `@Component`/`@Service`/etc.,
  no interception happens.
- A `@Audit` method must not be called from another method in the same
  instance (self-invocation bypasses the proxy).
- Ensure a `spring-boot-starter` is on the classpath so Spring Boot's
  autoconfiguration machinery runs.

### `final` class or method cannot be audited

smart-audit uses CGLIB class proxies (`proxyTargetClass = true`) so beans
without interfaces can be audited. CGLIB cannot subclass `final` classes or
override `final`/`private` methods.

### Two log lines per call

A custom `AuditEventPublisher` combined with an `@EventListener` on
`AuditApplicationEvent` will fire for each event. That is by design — both
channels run independently.

### Turn it off for a specific profile

```properties
# application-local.properties
smart-audit.enabled=false
```

## Configuration reference

| Property              | Type    | Default | Description                    |
|-----------------------|---------|---------|--------------------------------|
| `smart-audit.enabled` | boolean | `true`  | Activate the smart-audit aspect|

## Public API

| Type                                               | Purpose                                  |
|----------------------------------------------------|------------------------------------------|
| `com.smartaudit.annotation.Audit`                  | The annotation                           |
| `com.smartaudit.AuditEvent`                        | Immutable record handed to publishers    |
| `com.smartaudit.AuditStatus`                       | `SUCCESS` / `ERROR`                      |
| `com.smartaudit.AuditApplicationEvent`             | Spring event wrapper                     |
| `com.smartaudit.AuditActor` / `AuditActorType`     | Caller identity (`USER` email / `CLIENT` id) |
| `com.smartaudit.actor.AuditActorResolver`          | Strategy interface — replace actor resolution |
| `com.smartaudit.actor.SpringSecurityAuditActorResolver` | Default resolver (only if Spring Security present) |
| `com.smartaudit.publisher.AuditEventPublisher`     | Strategy interface — replace the default |
| `com.smartaudit.publisher.Slf4jAuditEventPublisher`| Default implementation                   |

## License

Apache License 2.0. See [LICENSE](LICENSE).
