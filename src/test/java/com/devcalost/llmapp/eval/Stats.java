package com.devcalost.llmapp.eval;

import java.util.Arrays;
import java.util.Random;

/** Small-sample statistics for eval results: a pass rate from 20 questions is a range, not a number. */
public final class Stats {

  public record Interval(double low, double high) {
    @Override
    public String toString() {
      return String.format("%.0f%% to %.0f%%", low * 100, high * 100);
    }
  }

  private Stats() {}

  /** 95% Wilson interval for passes out of n. */
  public static Interval wilson(int passes, int n) {
    if (n == 0) return new Interval(0, 1);
    double z = 1.96, p = (double) passes / n, z2 = z * z;
    double centre = (p + z2 / (2 * n)) / (1 + z2 / n);
    double half = z * Math.sqrt(p * (1 - p) / n + z2 / (4.0 * n * n)) / (1 + z2 / n);
    return new Interval(Math.max(0, centre - half), Math.min(1, centre + half));
  }

  /** 95% bootstrap interval for (pass rate of b) minus (pass rate of a), on the same questions. */
  public static Interval bootstrapDiff(boolean[] a, boolean[] b, int iterations, long seed) {
    Random random = new Random(seed);
    int n = a.length;
    double[] diffs = new double[iterations];
    for (int it = 0; it < iterations; it++) {
      int pa = 0, pb = 0;
      for (int i = 0; i < n; i++) {
        int j = random.nextInt(n);
        if (a[j]) pa++;
        if (b[j]) pb++;
      }
      diffs[it] = (double) (pb - pa) / n;
    }
    Arrays.sort(diffs);
    return new Interval(diffs[(int) (iterations * 0.025)], diffs[(int) (iterations * 0.975) - 1]);
  }
}