# smart-audit

Zero-configuration Spring Boot library exposing an `@Audit` annotation.
AOP-based method-level audit logging. Depends only on Spring Boot
autoconfigure, Spring AOP, AspectJ and SLF4J.

## Stack

- Java 17+ (compiled with `--release 17`), Maven
- Spring Boot 4.0.x via `spring-boot-dependencies` BOM; CI also tests 4.1.x
- Spring AOP + AspectJ runtime weaving
- SLF4J (default publisher logs via `com.smartaudit.Audit`)

## Key packages

| Package                       | Role                                                         |
|-------------------------------|--------------------------------------------------------------|
| `com.smartaudit`              | Public types: `AuditEvent`, `AuditStatus`, `AuditActor`, `AuditActorType`, `AuditApplicationEvent` |
| `com.smartaudit.annotation`   | `@Audit`                                                     |
| `com.smartaudit.actor`        | `AuditActorResolver`, `SpringSecurityAuditActorResolver` (optional Spring Security integration) |
| `com.smartaudit.aspect`       | `AuditAspect` — the AOP interceptor                          |
| `com.smartaudit.publisher`    | `AuditEventPublisher`, `Slf4jAuditEventPublisher`            |
| `com.smartaudit.autoconfigure`| `SmartAuditAutoConfiguration`, `SmartAuditProperties`        |

## Common commands

```bash
mvn clean verify         # build + tests + sources + javadoc
mvn test                 # tests only
mvn -Psecurity-audit clean verify  # CVE audit, blocks at CVSS >= 7.0
mvn -Prelease clean deploy   # publish to Maven Central (see RELEASE.md)
```

## Conventions

- Autoconfiguration entry point: `SmartAuditAutoConfiguration`, registered
  in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
- Every audited call produces an `AuditEvent` dispatched twice:
  - through the `AuditEventPublisher` bean (default: SLF4J logger);
  - as a Spring `AuditApplicationEvent` for `@EventListener` consumers.
- Original exceptions are always rethrown unchanged.
- Actor resolution: when Spring Security is on the classpath (optional deps),
  `SpringSecurityAuditActorResolver` records `email` claim → `USER`, else
  `client_id`/`azp`/`cid` claim → `CLIENT`, else principal name → `USER`.
  Spring Security is never required; without it `actor` is null.
- `@Audit(logArgs=true)` / `@Audit(logResult=true)` are opt-in and truncate
  to 2000 chars.
- Disable with `smart-audit.enabled=false`.
