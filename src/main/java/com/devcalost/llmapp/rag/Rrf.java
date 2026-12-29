package com.devcalost.llmapp.rag;

import org.springframework.ai.document.Document;

import java.util.*;

/** Reciprocal rank fusion: each list gives a document 1 / (60 + rank). Scores need no scaling. */
public class Rrf {
  public static final int K = 60;

  private Rrf() {

  }

  public static List<Document> fuse(List<List<Document>> rankedLists, int topK) {
    Map<String, Double> scores = new LinkedHashMap<>();
    Map<String, Document> byId = new LinkedHashMap<>();
    for (List<Document> list : rankedLists) {
      for (int rank = 0; rank < list.size(); rank++) {
          var d = list.get(rank);
          scores.merge(d.getId(), 1.0 / (K + rank + 1), Double::sum);
          byId.putIfAbsent(d.getId(), d);
      }
    }
    var sorted = new ArrayList<>(scores.entrySet());
    sorted.sort(Map.Entry.comparingByValue(Comparator.reverseOrder()));
    return sorted.stream()
        .limit(topK)
        .map(e -> byId.get(e.getKey())).toList();
  }
}
