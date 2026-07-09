package com.smartaudit.autoconfigure;

import com.smartaudit.actor.AuditActorResolver;
import com.smartaudit.actor.SpringSecurityAuditActorResolver;
import com.smartaudit.aspect.AuditAspect;
import com.smartaudit.publisher.AuditEventPublisher;
import com.smartaudit.publisher.Slf4jAuditEventPublisher;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

/**
 * Zero-configuration entry point for smart-audit.
 *
 * <p>Activated automatically when this jar is on the classpath of a Spring Boot
 * application. Registers:
 * <ul>
 *   <li>{@link Slf4jAuditEventPublisher} — default publisher, unless one is already defined.</li>
 *   <li>{@link AuditAspect} — the AOP interceptor for {@code @Audit}.</li>
 * </ul>
 *
 * <p>Disable via {@code smart-audit.enabled=false}.
 */
@AutoConfiguration
@ConditionalOnClass(ProceedingJoinPoint.class)
@ConditionalOnProperty(prefix = "smart-audit", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(SmartAuditProperties.class)
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class SmartAuditAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public AuditEventPublisher auditEventPublisher() {
        return new Slf4jAuditEventPublisher();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuditAspect smartAuditAspect(
            AuditEventPublisher publisher,
            ApplicationEventPublisher applicationEventPublisher,
            ObjectProvider<AuditActorResolver> actorResolver
    ) {
        return new AuditAspect(publisher, applicationEventPublisher, actorResolver.getIfAvailable());
    }

    /**
     * Registered only when Spring Security is present: resolves the actor from
     * the {@code SecurityContextHolder} — {@code email} claim for user tokens,
     * {@code client_id}/{@code azp}/{@code cid} claim for client-credentials
     * tokens, principal name otherwise.
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.security.core.context.SecurityContextHolder")
    static class SpringSecurityActorConfiguration {

        @Bean
        @ConditionalOnMissingBean
        AuditActorResolver auditActorResolver() {
            return new SpringSecurityAuditActorResolver();
        }
    }
}
