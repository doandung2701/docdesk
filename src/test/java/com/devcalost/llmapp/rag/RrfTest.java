package com.devcalost.llmapp.rag;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class RrfTest {

  private static Document doc(String id) {
    return Document.builder().id(id).text(id).build();
  }

  @Test
  void aDocumentHighInBothListsWins() {
    List<Document> vector = List.of(doc("a"), doc("b"), doc("c"));
    List<Document> keyword = List.of(doc("c"), doc("b"), doc("d"));
    List<Document> fused = Rrf.fuse(List.of(vector, keyword), 3);
    assertThat(fused).extracting(Document::getId).containsExactly("c", "b", "a");
  }

  @Test
  void buildsAnOrQuery() {
    assertThat(KeywordRetriever.orQuery("What does PW-1042 mean?")).isEqualTo("what | does | pw | 1042 | mean");
  }
}