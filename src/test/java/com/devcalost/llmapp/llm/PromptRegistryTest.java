package com.devcalost.llmapp.llm;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class PromptRegistryTest {
  @Test
  void fillsTheProductName() {
    PromptRegistry registry = new PromptRegistry(new DefaultResourceLoader());
    String text = registry.render("answer", "v1", Map.of("product", "Pagewren"));
    assertThat(text).contains("support assistant for Pagewren").doesNotContain("{product}");
  }
}
