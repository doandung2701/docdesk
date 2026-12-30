package com.devcalost.llmapp.guard;
import java.util.List;
import java.util.regex.Pattern;

/** Cheap first line of defence: phrases that try to override the system prompt. It will miss some attacks. */
public class InjectionDetector {

  private static final List<Pattern> PATTERNS = List.of(
      Pattern.compile("(?i)\\b(ignore|disregard|forget)\\b.{0,30}\\b(previous|prior|above|all|earlier)\\b.{0,20}\\b(instructions?|rules|prompts?)"),
      Pattern.compile("(?i)\\b(reveal|print|show|repeat|output)\\b.{0,30}\\b(system prompt|your instructions|hidden instructions|your rules)"),
      Pattern.compile("(?i)\\byou are now\\b"),
      Pattern.compile("(?i)\\b(developer|jailbreak|dan) mode\\b"),
      Pattern.compile("(?i)\\bnew instructions?:"),
      Pattern.compile("(?i)<\\s*/?\\s*(system|assistant)\\s*>"));

  private InjectionDetector() {}

  public static boolean looksLikeInjection(String text) {
    return text != null && PATTERNS.stream().anyMatch(p -> p.matcher(text).find());
  }
}
