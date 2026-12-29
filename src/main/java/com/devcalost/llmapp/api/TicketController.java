package com.devcalost.llmapp.api;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The human step: a draft ticket only reaches the team after its owner confirms it. */
@RestController
@RequestMapping("/api/tickets")
class TicketController {

  record Ticket(long id, String category, String summary, String status) {}

  private final JdbcClient jdbc;

  TicketController(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping
  List<Ticket> mine(@RequestHeader("X-User-Id") String userId) {
    return jdbc.sql("SELECT id, category, summary, status FROM tickets WHERE user_id = ? ORDER BY id DESC")
        .param(userId).query(Ticket.class).list();
  }

  @PostMapping("/{id}/confirm")
  Ticket confirm(@RequestHeader("X-User-Id") String userId, @PathVariable long id) {
    int updated = jdbc.sql("UPDATE tickets SET status = 'OPEN' WHERE id = ? AND user_id = ? AND status = 'DRAFT'")
        .params(id, userId).update();
    if (updated == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No draft ticket " + id);
    return jdbc.sql("SELECT id, category, summary, status FROM tickets WHERE id = ?")
        .param(id).query(Ticket.class).single();
  }
}