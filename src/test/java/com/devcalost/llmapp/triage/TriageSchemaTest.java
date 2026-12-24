package com.devcalost.llmapp.triage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.io.ClassPathResource;

/** Fails when the Triage record changes shape. Review the change, then update the stored schema. */
class TriageSchemaTest {

  @Test
  void schemaMatchesTheStoredVersion() throws Exception {
    String current = new BeanOutputConverter<>(Triage.class).getJsonSchema().strip();
    String stored = new ClassPathResource("schemas/triage.v1.json")
        .getContentAsString(StandardCharsets.UTF_8).strip();
    assertThat(current)
        .as("Triage schema changed. If on purpose, copy this into schemas/triage.v1.json:%n%s", current)
        .isEqualTo(stored);
  }
}