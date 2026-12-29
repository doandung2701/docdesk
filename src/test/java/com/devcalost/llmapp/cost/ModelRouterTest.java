package com.devcalost.llmapp.cost;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ModelRouterTest {

  private final ModelRouter router = new ModelRouter("cheap", "strong");

  @Test
  void shortSimpleQuestionsGoCheap() {
    assertThat(router.choose("How many highlight colors are there?")).isEqualTo("cheap");
  }

  @Test
  void troubleGoesStrong() {
    assertThat(router.choose("Why was I charged twice this month?")).isEqualTo("strong");
    assertThat(router.choose("Import shows error PW-1042")).isEqualTo("strong");
  }
}