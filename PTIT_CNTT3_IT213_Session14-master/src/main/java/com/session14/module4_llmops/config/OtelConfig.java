package com.session14.module4_llmops.config;

import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.aop.ObservedAspect;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class OtelConfig {

    @Bean
    @ConditionalOnBean(ObservationRegistry.class)
    public ObservedAspect observedAspect(ObservationRegistry observationRegistry) {
        log.info("[LLMOps] ObservedAspect đã được khởi tạo — @Observed annotation sẵn sàng");
        return new ObservedAspect(observationRegistry);
    }
}
