package com.devcalost.llmapp.cost;

import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Short, simple questions go to the cheap model; long or tricky ones to the strong model. */
@Component
public class ModelRouter {

  private static final List<String> HARD_WORDS =
      List.of("why", "compare", "difference", "not working", "error", "refund", "charged", "bug");

  private final String cheap;
  private final String strong;

  public ModelRouter(@Value("${docdesk.models.cheap}") String cheap, @Value("${docdesk.models.strong}") String strong) {
    this.cheap = cheap;
    this.strong = strong;
  }

  public String choose(String question) {
    String q = question.toLowerCase(Locale.ROOT);
    int words = q.isBlank() ? 0 : q.trim().split("\\s+").length;
    boolean hard = words > 25 || HARD_WORDS.stream().anyMatch(q::contains);
    return hard ? strong : cheap;
  }

  public String cheap() {
    return cheap;
  }
}