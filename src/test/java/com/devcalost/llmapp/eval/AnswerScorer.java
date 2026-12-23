package com.devcalost.llmapp.eval;

import java.util.List;

public class AnswerScorer {
  public  record Score(boolean lengthOk, double keywordShare, boolean noForbidden, boolean formatOk) {
    public double total() {
      return (lengthOk ? 1 : 0) + keywordShare + (noForbidden ? 1 : 0) + (formatOk ? 1 : 0);
    }
  }

  private static final List<String> FORBIDDEN = List.of("As an AI", "I think", "I believe");

  public Score score(String answer, List<String> mustContain) {
    String a = answer == null ? "" : answer;
    int words = a.isBlank() ? 0 : a.trim().split("\\s+").length;
    boolean lengthOk = words > 0 && words <= 150;
    long hits = mustContain.stream().filter(k -> a.toLowerCase().contains(k.toLowerCase())).count();
    double keywordShare = mustContain.isEmpty() ? 1.0 : (double) hits / mustContain.size();
    boolean noForbidden = FORBIDDEN.stream().noneMatch(f -> a.toLowerCase().contains(f.toLowerCase()));
    String firstLine = a.lines().findFirst().orElse("");
    boolean formatOk = !firstLine.isBlank() && !firstLine.trim().startsWith("1.");
    return new Score(lengthOk, keywordShare, noForbidden, formatOk);
  }

}
