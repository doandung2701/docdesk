package com.devcalost.llmapp.ship;

import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;

/** Turns on @Retryable and @ConcurrencyLimit from Spring Framework 7. */
@Configuration
@EnableResilientMethods
public class ResilienceConfig {
}
