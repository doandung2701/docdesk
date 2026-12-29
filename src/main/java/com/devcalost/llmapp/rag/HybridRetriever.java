package com.devcalost.llmapp.rag;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.List;

/** Vector search and keyword search side by side, fused with RRF. */
@Component
public class HybridRetriever implements Retriever {
  private final VectorRetriever vector;
  private final KeywordRetriever keyword;

  public HybridRetriever(VectorRetriever vector, KeywordRetriever keyword) {
    this.vector = vector;
    this.keyword = keyword;
  }


  @Override
  public List<Document> retrieve(String question, int k) {
    int wide = k * 3;
    return Rrf
        .fuse(List.of(vector.retrieve(question, wide), keyword
            .retrieve(question, wide)), k);
  }
}
