package com.devcalost.llmapp.guard;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the Presidio analyzer (POST /analyze) and replaces each finding with its type, such as <PERSON>. */
@Component
public class PresidioClient {
  record Finding(String entity_type, int start, int end, double score) {}

  private final String url;
  private final RestClient http;

  public PresidioClient(@Value("${docdesk.pii.presidio-url:}") String url, RestClient.Builder builder) {
    this.url = url;
    this.http = builder.build();
  }
  public boolean enabled() {
    return url != null && !url.isBlank();
  }
  public String redact(String text) {
    var findings = http.post()
        .uri(url + "/analyze")
        .body(Map.of("text", text, "language", "en", "score_threshold", 0.5))
        .retrieve()
        .body(new ParameterizedTypeReference<List<Finding>>() {});
    if (findings == null || findings.isEmpty()) return text;
    StringBuilder sb = new StringBuilder(text);
    // Replace from the end, so earlier offsets stay valid.
    findings.stream()
        .sorted(Comparator.comparingInt(Finding::start).reversed())
        .forEach(f -> sb.replace(f.start(), f.end(), "<" + f.entity_type() + ">"));
    return sb.toString();
  }


}
