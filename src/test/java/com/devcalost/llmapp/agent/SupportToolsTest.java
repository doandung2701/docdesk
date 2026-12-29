package com.devcalost.llmapp.agent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.devcalost.llmapp.support.FakeEmbeddingConfig;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(FakeEmbeddingConfig.class)
class SupportToolsTest {

  @Autowired SupportTools tools;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void clean() {
    jdbc.sql("DELETE FROM tickets").update();
  }

  @Test
  void readsOnlyTheSignedInUsersAccount() {
    SupportTools.AccountInfo ben = tools.getAccount(new ToolContext(Map.of("userId", "u-200")));
    assertThat(ben.plan()).isEqualTo("PRO");
    assertThat(ben.deviceLimit()).isEqualTo(10);
    assertThatThrownBy(() -> tools.getAccount(new ToolContext(Map.of()))).hasMessageContaining("No signed-in user");
  }

  @Test
  void draftsATicketThatWaitsForConfirmation() {
    String reply = tools.draftTicket("BUG_REPORT", "Highlights vanish after sync.", new ToolContext(Map.of("userId", "u-100")));
    assertThat(reply).startsWith("Draft ticket ");
    String status = jdbc.sql("SELECT status FROM tickets WHERE user_id = 'u-100'").query(String.class).single();
    assertThat(status).isEqualTo("DRAFT");
  }
}