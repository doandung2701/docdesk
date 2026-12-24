package com.devcalost.llmapp.ingest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@Profile("ingest")
public class IngestJob implements CommandLineRunner {
  private final Ingestor ingestor;
  private final String corpusDir;

  IngestJob(Ingestor ingestor, @Value("${docdesk.ingest.dir:corpus}") String corpusDir) {
    this.ingestor = ingestor;
    this.corpusDir = corpusDir;
  }
  @Override
  public void run(String... args) throws Exception {
    int added = ingestor.ingest(Path.of(corpusDir));
    System.out.println("Embedded " + added + " new chunks");
  }
}
