package com.smartaudit.autoconfigure;

import com.smartaudit.actor.AuditActorResolver;
import com.smartaudit.actor.SpringSecurityAuditActorResolver;
import com.smartaudit.aspect.AuditAspect;
import com.smartaudit.publisher.AuditEventPublisher;
import com.smartaudit.publisher.Slf4jAuditEventPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class SmartAuditAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(SmartAuditAutoConfiguration.class));

    @Test
    void registersDefaultBeansWithNoConfiguration() {
        runner.run(ctx -> {
            assertThat(ctx).hasSingleBean(AuditAspect.class);
            assertThat(ctx).hasSingleBean(AuditEventPublisher.class);
            assertThat(ctx.getBean(AuditEventPublisher.class))
                    .isInstanceOf(Slf4jAuditEventPublisher.class);
            assertThat(ctx).hasSingleBean(SmartAuditProperties.class);
        });
    }

    @Test
    void userProvidedPublisherReplacesDefault() {
        AuditEventPublisher custom = event -> { /* noop */ };

        runner.withBean("auditEventPublisher", AuditEventPublisher.class, () -> custom)
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(AuditEventPublisher.class);
                    assertThat(ctx.getBean(AuditEventPublisher.class)).isSameAs(custom);
                });
    }

    @Test
    void disablingPropertyRemovesAllBeans() {
        runner.withPropertyValues("smart-audit.enabled=false")
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean(AuditAspect.class);
                    assertThat(ctx).doesNotHaveBean(AuditEventPublisher.class);
                });
    }

    @Test
    void springSecurityOnClasspath_registersActorResolver() {
        runner.run(ctx -> {
            assertThat(ctx).hasSingleBean(AuditActorResolver.class);
            assertThat(ctx.getBean(AuditActorResolver.class))
                    .isInstanceOf(SpringSecurityAuditActorResolver.class);
        });
    }

    @Test
    void withoutSpringSecurity_contextStillStartsAndNoResolverRegistered() {
        runner.withClassLoader(new FilteredClassLoader(SecurityContextHolder.class))
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(AuditAspect.class);
                    assertThat(ctx).doesNotHaveBean(AuditActorResolver.class);
                });
    }

    @Test
    void userProvidedActorResolverReplacesDefault() {
        AuditActorResolver custom = () -> null;

        runner.withBean("auditActorResolver", AuditActorResolver.class, () -> custom)
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(AuditActorResolver.class);
                    assertThat(ctx.getBean(AuditActorResolver.class)).isSameAs(custom);
                });
    }

    @Test
    void userProvidedAspectReplacesDefault() {
        runner.withUserConfiguration(CustomAspectConfig.class).run(ctx -> {
            assertThat(ctx).hasSingleBean(AuditAspect.class);
            assertThat(ctx.getBean(AuditAspect.class)).isSameAs(CustomAspectConfig.INSTANCE);
        });
    }

    @Configuration
    static class CustomAspectConfig {
        static final AuditAspect INSTANCE = new AuditAspect(event -> {}, null);

        @Bean
        AuditAspect smartAuditAspect() {
            return INSTANCE;
        }
    }
}
