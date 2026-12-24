package com.devcalost.llmapp.rag;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Recall@5 with the real embedding model. Ingest the corpus first, then run ./gradlew evalTest. */
@Tag("eval")
@SpringBootTest
class RetrievalRecallTest {

  @Autowired VectorStore store;

  @Test
  void recallAt5() {
    List<RetrievalCase> cases = RetrievalCase.load();
    int found = 0;
    for (RetrievalCase c : cases) {
      List<String> sources = store.similaritySearch(SearchRequest.builder().query(c.query()).topK(5).build())
          .stream().map(d -> (String) d.getMetadata().get("source")).toList();
      if (sources.contains(c.expected())) {
        found++;
      } else {
        System.out.printf("MISS %-45s expected %s got %s%n", c.query(), c.expected(), sources);
      }
    }
    System.out.printf("RECALL@5 = %d/%d%n", found, cases.size());
  }
}