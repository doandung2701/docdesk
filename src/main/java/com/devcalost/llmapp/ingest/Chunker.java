package com.devcalost.llmapp.ingest;

import java.util.ArrayList;
import java.util.List;

public final class Chunker {

  private Chunker() {}

  /** Packs paragraphs into chunks of about `size` words, carrying `overlap` words into the next chunk. */
  public static List<String> chunk(String text, int size, int overlap) {
    List<String> chunks = new ArrayList<>();
    List<String> words = new ArrayList<>();
    for (String para : text.split("\\n\\s*\\n")) {
      if (para.isBlank()) continue;
      words.addAll(List.of(para.strip().split("\\s+")));
      if (words.size() >= size) {
        chunks.add(String.join(" ", words));
        words = new ArrayList<>(words.subList(Math.max(0, words.size() - overlap), words.size()));
      }
    }
    if (words.size() > overlap || chunks.isEmpty()) {
      chunks.add(String.join(" ", words));
    }
    return chunks;
  }
}