package com.devcalost.llmapp.rag;

import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

/** Dense retrieval: the question's embedding against the chunk embeddings in pgvector. */
@Component
public class VectorRetriever implements Retriever {

  private final VectorStore store;

  public VectorRetriever(VectorStore store) {
    this.store = store;
  }

  @Override
  public List<Document> retrieve(String question, int k) {
    return store.similaritySearch(SearchRequest.builder().query(question).topK(k).build());
  }
}