package com.devcalost.llmapp.rag;

import java.util.List;
import org.springframework.ai.document.Document;

/** Finds the k chunks that best match a question. Step 7 adds a hybrid version. */
public interface Retriever {

  List<Document> retrieve(String question, int k);
}