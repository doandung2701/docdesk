package com.devcalost.llmapp.rag;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Recall@5 and MRR for each retrieval mode, with the real embedding model. Ingest the corpus first. */
@Tag("eval")
@SpringBootTest
class RetrievalBenchmarkTest {

  @Autowired VectorRetriever vector;
  @Autowired HybridRetriever hybrid;
  @Autowired LlmReranker reranker;

  @Test
  void compareModes() {
    Map<String, Retriever> modes = Map.of(
        "vector", vector,
        "hybrid", hybrid,
        "rerank", (q, k) -> reranker.rerank(q, hybrid.retrieve(q, k * 2), k));
    List<RetrievalCase> cases = RetrievalCase.load();
    for (String mode : List.of("vector", "hybrid", "rerank")) {
      int found = 0;
      double rr = 0;
      long start = System.currentTimeMillis();
      for (RetrievalCase c : cases) {
        List<String> sources = modes.get(mode).retrieve(c.query(), 5).stream()
            .map(d -> (String) d.getMetadata().get("source")).toList();
        int rank = sources.indexOf(c.expected());
        if (rank >= 0) {
          found++;
          rr += 1.0 / (rank + 1);
        }
      }
      System.out.printf("%-7s recall@5=%d/%d  MRR=%.2f  avg %d ms%n", mode, found, cases.size(),
          rr / cases.size(), (System.currentTimeMillis() - start) / cases.size());
    }
  }
}