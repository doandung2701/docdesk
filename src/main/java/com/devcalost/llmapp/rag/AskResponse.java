package com.devcalost.llmapp.rag;

import java.util.List;

/** model, tokens and cached arrive in step 10, so you can see what each answer cost. */
public record AskResponse(String answer, List<Citation> citations, String standaloneQuestion,
                          String model, int tokens, boolean cached) {

  public AskResponse asCached() {
    return new AskResponse(answer, citations, standaloneQuestion, model, 0, true);
  }
}