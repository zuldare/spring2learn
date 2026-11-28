package com.spring2learn.box.tx;

import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class WalletRepository {
    private final JdbcTemplate jdbc;

    public WalletRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void debit(String athlete, BigDecimal amount) {
        int rows = jdbc.update("UPDATE wallet SET balance = balance - ? WHERE athlete = ? AND balance >= ?",
            amount, athlete, amount);
        if (rows == 0) {
            throw new InsufficientFundsException(athlete);
        }
    }

    public BigDecimal balance(String athlete) {
        return jdbc.queryForObject("SELECT balance FROM wallet WHERE athlete = ?", BigDecimal.class, athlete);
    }
}
