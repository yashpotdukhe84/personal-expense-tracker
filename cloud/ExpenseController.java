package com.yash.tracker;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ExpenseController {
    private final JdbcTemplate db;

    public ExpenseController(JdbcTemplate db) {
        this.db = db;
    }

    private String owner() {
        return org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getName();
    }

    public record Expense(Long id, @NotBlank @Size(max=80) String title,
                          @NotBlank @Size(max=30) String category,
                          @NotNull @Positive @Digits(integer=10, fraction=2) BigDecimal amount,
                          @NotNull LocalDate date) {}

    public record Budget(@NotNull @Positive @Digits(integer=10, fraction=2) BigDecimal amount) {}
    public record Summary(List<Expense> expenses, BigDecimal total, BigDecimal budget) {}

    @GetMapping("/months/{month}")
    public Summary report(@PathVariable YearMonth month) {
        var expenses = db.query("""
                SELECT * FROM expenses WHERE account_name=? AND spent_on >= ? AND spent_on < ?
                ORDER BY spent_on DESC, id DESC
                """, (rs, row) -> new Expense(rs.getLong("id"), rs.getString("title"),
                rs.getString("category"), rs.getBigDecimal("amount"),
                rs.getDate("spent_on").toLocalDate()),
                owner(), month.atDay(1), month.plusMonths(1).atDay(1));

        var total = expenses.stream().map(Expense::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        var budget = db.queryForObject("SELECT MAX(amount) FROM budgets WHERE account_name=? AND month_key=?",
                BigDecimal.class, owner(), month.toString());
        return new Summary(expenses, total, budget);
    }

    @PutMapping("/months/{month}/budget")
    public void saveBudget(@PathVariable YearMonth month, @Valid @RequestBody Budget budget) {
        db.update("""
                INSERT INTO budgets(account_name, month_key, amount) VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE amount=?
                """, owner(), month.toString(), budget.amount(), budget.amount());
    }

    @PostMapping("/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public void add(@Valid @RequestBody Expense e) {
        db.update("INSERT INTO expenses(account_name,title,category,amount,spent_on) VALUES (?,?,?,?,?)",
                owner(), e.title().trim(), e.category().trim(), e.amount(), e.date());
    }

    @PutMapping("/expenses/{id}")
    public void edit(@PathVariable long id, @Valid @RequestBody Expense e) {
        checkFound(db.update("UPDATE expenses SET title=?,category=?,amount=?,spent_on=? WHERE account_name=? AND id=?",
                e.title().trim(), e.category().trim(), e.amount(), e.date(), owner(), id));
    }

    @DeleteMapping("/expenses/{id}")
    public void delete(@PathVariable long id) {
        checkFound(db.update("DELETE FROM expenses WHERE account_name=? AND id=?", owner(), id));
    }

    private void checkFound(int count) {
        if (count == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
