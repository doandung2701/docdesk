package com.devcalost.llmapp.intent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class IntentParseTest {
  @Test
  void readsTheLastAnswerLine() {
    assertThat(IntentClassifier.parse("The user asks about money.\nANSWER: BILLING")).isEqualTo(Intent.BILLING);
  }

  @Test
  void fallsBackWhenTheLabelIsMissingOrUnknown() {
    assertThat(IntentClassifier.parse("I am not sure")).isEqualTo(Intent.OUT_OF_SCOPE);
    assertThat(IntentClassifier.parse("ANSWER: PAYMENTS")).isEqualTo(Intent.OUT_OF_SCOPE);
  }
}
