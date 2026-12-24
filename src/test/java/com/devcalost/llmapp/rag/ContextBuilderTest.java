package com.devcalost.llmapp.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class ContextBuilderTest {

  private static Document doc(String text) {
    return new Document(text);
  }

  @Test
  void fitStopsAtTheBudget() {
    List<Document> ranked = List.of(doc("a".repeat(400)), doc("b".repeat(400)), doc("c".repeat(400)));
    assertThat(ContextBuilder.fit(ranked, 250)).hasSize(2);
  }

  @Test
  void edgeOrderPutsTheBestAtBothEnds() {
    List<Document> ranked = List.of(doc("1"), doc("2"), doc("3"), doc("4"), doc("5"));
    List<String> order = ContextBuilder.edgeOrder(ranked).stream().map(Document::getText).toList();
    assertThat(order.getFirst()).isEqualTo("1");
    assertThat(order.getLast()).isEqualTo("2");
    assertThat(order.get(2)).isEqualTo("5");
  }
}