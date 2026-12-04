package com.example.spacecatsmarket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spacecatsmarket.exception.FeatureNotAvailableException;
import com.example.spacecatsmarket.feature.FeatureToggleAspect;
import com.example.spacecatsmarket.feature.FeatureToggleService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

class CosmoCatServiceTest {

    // real aspect + property binding, no web layer: proves the proxy actually checks the flag
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(AopConfig.class, FeatureToggleService.class,
                    FeatureToggleAspect.class, CosmoCatService.class);

    @Test
    void getCosmoCats_flagEnabled_returnsCats() {
        runner.withPropertyValues("feature.cosmoCats.enabled=true")
                .run(ctx -> assertThat(ctx.getBean(CosmoCatService.class).getCosmoCats())
                        .containsExactly("Nebula", "Comet", "Pulsar"));
    }

    @Test
    void getCosmoCats_flagDisabled_throws() {
        runner.withPropertyValues("feature.cosmoCats.enabled=false")
                .run(ctx -> assertThatThrownBy(() -> ctx.getBean(CosmoCatService.class).getCosmoCats())
                        .isInstanceOf(FeatureNotAvailableException.class)
                        .hasMessageContaining("cosmoCats"));
    }

    @Test
    void getCosmoCats_flagMissing_throws() {
        runner.run(ctx -> assertThatThrownBy(() -> ctx.getBean(CosmoCatService.class).getCosmoCats())
                .isInstanceOf(FeatureNotAvailableException.class));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAspectJAutoProxy
    @EnableConfigurationProperties
    static class AopConfig {
    }
}
