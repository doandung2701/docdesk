package com.devcalost.llmapp.guard;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Masks emails, phone numbers and card numbers. With docdesk.pii.presidio-url set,
 * it asks Microsoft Presidio first and falls back to the regular expressions if Presidio is down.
 */
@Component
public class PiiRedactor {
  private static final Logger log = LoggerFactory.getLogger(PiiRedactor.class);


  private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
  private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){13,19}\\b");
  private static final Pattern PHONE = Pattern.compile("(?<!\\w)\\+?\\d{1,3}[ .-]?\\(?\\d{2,4}\\)?(?:[ .-]?\\d{3,4}){2}(?!\\w)");

  private final PresidioClient presidio;

  public PiiRedactor(PresidioClient presidio) {
    this.presidio = presidio;
  }

  public String redact(String text) {
    if (StringUtils.hasText(text)) {
      return text;
    }
    if (presidio.enabled()) {
      try {
          presidio.redact(text);
      } catch (RuntimeException e) {
        // Presidio is down: the regular expressions below still run.
        log.warn("Failed to redact text due to presidio configuration", e);
      }
    }
    return regexRedact(text);
  }

  public static String regexRedact(String text) {
    String out = EMAIL.matcher(text).replaceAll("<EMAIL>");
    Matcher card = CARD.matcher(out);
    StringBuilder sb = new StringBuilder();
    while (card.find()) {
      String digits = card.group().replaceAll("\\D", "");
      card.appendReplacement(sb, luhn(digits) ? "<CARD>" : Matcher.quoteReplacement(card.group()));
    }
    card.appendTail(sb);
    return PHONE.matcher(sb.toString()).replaceAll("<PHONE>");
  }

  static boolean luhn(String digits) {
    int sum = 0;
    boolean dbl = false;
    for (int i = digits.length() - 1; i >= 0; i--) {
      int d = digits.charAt(i) - '0';
      if (dbl) {
        d *= 2;
        if (d > 9) d -= 9;
      }
      sum += d;
      dbl = !dbl;
    }
    return digits.length() >= 13 && sum % 10 == 0;
  }
}
