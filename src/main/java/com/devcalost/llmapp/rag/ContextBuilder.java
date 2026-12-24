package com.devcalost.llmapp.rag;

import org.springframework.ai.document.Document;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Keeps each part of the prompt inside its token budget. */
public final class ContextBuilder {
  public record Budget(int system, int history, int passages, int answer) {
    public static Budget standard() {
      return new Budget(800, 1_500, 4_000, 1_000);
    }
  }
  private ContextBuilder() {}
  /** Rough estimate: 4 characters per token. Calibrate it against input_tokens in the calls table. */
  public static int tokens(String s) {
    return s == null ? 0 : s.length() / 4;
  }
  /** Keeps documents in rank order until the token limit is reached. */
  public static List<Document> fit(List<Document> ranked, int limit) {
    List<Document> kept = new ArrayList<>();
    int used = 0;
    for (Document d : ranked) {
      int t = tokens(d.getText());
      if (used + t > limit) break;
      kept.add(d);
      used += t;
    }
    return kept;
  }
  /** Puts the strongest documents at the start and the end, the weakest in the middle. */
  public static List<Document> edgeOrder(List<Document> ranked) {
    Deque<Document> out = new ArrayDeque<>();
    for (int i = ranked.size() - 1; i >= 0; i--) {
      if (i % 2 == 0) out.addFirst(ranked.get(i)); else out.addLast(ranked.get(i));
    }
    return new ArrayList<>(out);
  }
}
