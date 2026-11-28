package com.spring2learn.box.propagation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {
    private final JdbcTemplate jdbc;

    public InvoiceService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // @step:rules
    @Transactional(rollbackFor = InvoiceException.class)    // a checked exception that DOES roll back
    public void bookAndInvoice(String athlete) throws InvoiceException {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        throw new InvoiceException();
    }

    @Transactional(noRollbackFor = SoftWarningException.class) // a runtime exception that does NOT
    public void bookWithWarning(String athlete) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        throw new SoftWarningException();
    }
    // @end
}
