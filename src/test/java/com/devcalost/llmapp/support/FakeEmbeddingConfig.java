package com.devcalost.llmapp.support;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Import this in a test to replace the Ollama embedding model with FakeEmbeddingModel. */
@TestConfiguration
public class FakeEmbeddingConfig {

  @Bean
  @Primary
  EmbeddingModel fakeEmbeddingModel() {
    return new FakeEmbeddingModel();
  }
}