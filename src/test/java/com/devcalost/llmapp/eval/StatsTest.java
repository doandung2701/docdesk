package com.devcalost.llmapp.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class StatsTest {

  @Test
  void sixteenOfTwentyIsAWideRange() {
    Stats.Interval i = Stats.wilson(16, 20);
    assertThat(i.low()).isCloseTo(0.584, within(0.01));
    assertThat(i.high()).isCloseTo(0.919, within(0.01));
  }

  @Test
  void identicalRunsGiveZeroDifference() {
    boolean[] a = {true, false, true, true, false};
    Stats.Interval i = Stats.bootstrapDiff(a, a, 1000, 42);
    assertThat(i.low()).isZero();
    assertThat(i.high()).isZero();
  }
}