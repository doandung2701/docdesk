package com.devcalost.llmapp.agent;

import com.devcalost.llmapp.rag.AskService;
import com.devcalost.llmapp.rag.Retriever;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * The agent's three tools. The user id never comes from the model: it comes from ToolContext,
 * which the controller fills from the signed-in user. So the model cannot read someone else's account.
 */
@Component
public class SupportTools {
  public record AccountInfo(String plan, int devicesUsed, int deviceLimit, LocalDate renewsOn) {}

  private final Retriever retriever;;
  private final JdbcClient jdbc;
  public SupportTools(Retriever retriever, JdbcClient jdbc) {
    this.retriever = retriever;
    this.jdbc = jdbc;
  }
  @Tool(description = "Search the Pagewren help center. Returns numbered passages with their page names.")
  public String searchDocs(@ToolParam(description = "What to search for, in a few words") String query) {
    List<Document> docs = retriever.retrieve(query, 4);
    return docs.isEmpty() ? "No help pages matched." : AskService.numbered(docs);
  }

  @Tool(description = "Get the signed-in user's plan, devices in use, device limit and renewal date.")
  public AccountInfo getAccount(ToolContext context) {
    String userId = userId(context);
    return jdbc.sql("SELECT plan, devices_used, renews_on FROM accounts WHERE user_id = ?")
        .param(userId)
        .query((rs, i) -> new AccountInfo(rs.getString("plan"), rs.getInt("devices_used"),
            deviceLimit(rs.getString("plan")),
            rs.getDate("renews_on") == null ? null : rs.getDate("renews_on").toLocalDate()))
        .optional()
        .orElseThrow(() -> new IllegalStateException("No account for this user"));
  }

  @Tool(description = "Draft a support ticket for the signed-in user. "
      + "The ticket is only a draft: the user must confirm it before the support team sees it.")
  public String draftTicket(
      @ToolParam(description = "One of: BUG_REPORT, ACCOUNT, BILLING, HOW_TO") String category,
      @ToolParam(description = "One or two sentences that describe the problem") String summary,
      ToolContext context) {
    Long id = jdbc.sql("INSERT INTO tickets (user_id, category, summary) VALUES (?, ?, ?) RETURNING id")
        .params(userId(context), category, summary)
        .query(Long.class)
        .single();
    return "Draft ticket " + id + " created. Tell the user to confirm it with POST /api/tickets/" + id + "/confirm.";
  }

  static int deviceLimit(String plan) {
    return switch (plan) {
      case "FREE" -> 2;
      case "PRO", "TEAM" -> 10;
      default -> 0;
    };
  }

  private static String userId(ToolContext context) {
    Object id = context.getContext().get("userId");
    if (id == null) throw new IllegalStateException("No signed-in user");
    return id.toString();
  }
}
