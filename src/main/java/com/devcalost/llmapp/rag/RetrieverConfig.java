package com.devcalost.llmapp.rag;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** Picks the retriever AskService uses: docdesk.retrieval.mode = vector, hybrid or rerank. */
@Configuration
class RetrieverConfig {

  @Bean
  @Primary
  Retriever retriever(@Value("${docdesk.retrieval.mode:hybrid}") String mode,
                      VectorRetriever vector, HybridRetriever hybrid, LlmReranker reranker) {
    return switch (mode) {
      case "vector" -> vector;
      case "hybrid" -> hybrid;
      case "rerank" -> (question, k) -> reranker.rerank(question, hybrid.retrieve(question, k * 2), k);
      default -> throw new IllegalArgumentException("Unknown docdesk.retrieval.mode: " + mode);
    };
  }

  static List<String> modes() {
    return List.of("vector", "hybrid", "rerank");
  }
}