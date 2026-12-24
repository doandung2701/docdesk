package com.devcalost.llmapp.triage;

import com.devcalost.llmapp.intent.Intent;
import jakarta.validation.constraints.*;

public record Triage(
    @NotNull Intent intent,
    @NotNull String area,
    @Min(1) @Max(5) int urgency,
    boolean needsHuman,
    @NotBlank @Size(max = 200) String summary,
    @DecimalMin("0.0") @DecimalMax("1.0") double confidence
) {

  public static Triage fallback(String question) {
    var shortQuestion = question.length() > 150 ?
        question.substring(0, 150)  : question;
    return new Triage(Intent.OUT_OF_SCOPE,
        "unknown", 3, true, "Needs a person: " + shortQuestion,
        0.0);
  }

}
