package com.devcalost.llmapp.ingest;

import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Re-ingests the corpus every night, so edited pages are embedded again. Off unless docdesk.ingest.scheduled=true. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "docdesk.ingest.scheduled", havingValue = "true")
class ScheduledIngest {

  private static final Logger log = LoggerFactory.getLogger(ScheduledIngest.class);

  private final Ingestor ingestor;
  private final Path dir;

  ScheduledIngest(Ingestor ingestor, @Value("${docdesk.ingest.dir:corpus}") String dir) {
    this.ingestor = ingestor;
    this.dir = Path.of(dir);
  }

  @Scheduled(cron = "${docdesk.ingest.cron:0 0 3 * * *}")
  void run() throws Exception {
    log.info("Nightly ingest added {} chunks", ingestor.ingest(dir));
  }
}