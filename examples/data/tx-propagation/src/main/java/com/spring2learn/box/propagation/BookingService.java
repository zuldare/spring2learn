package com.spring2learn.box.propagation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final LoyaltyService loyalty;
    private final StrictServices strict;

    public BookingService(JdbcTemplate jdbc, AuditService audit, LoyaltyService loyalty, StrictServices strict) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.loyalty = loyalty;
        this.strict = strict;
    }

    // @step:problem
    @Transactional
    public void bookWithSharedAudit(String athlete, boolean full) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        audit.logRequired("booking attempt by " + athlete); // joins THIS transaction…
        if (full) throw new ClassFullException();           // …so the rollback erases the audit too
    }
    // @end

    @Transactional
    public void bookWithOwnAudit(String athlete, boolean full) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        audit.logRequiresNew("booking attempt by " + athlete); // its own transaction, already committed
        if (full) throw new ClassFullException();
    }

    // @step:rollback-only
    @Transactional
    public void bookIgnoringLoyalty(String athlete) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        try {
            loyalty.addPoints(athlete);   // REQUIRED: same transaction, now marked rollback-only
        } catch (LoyaltyDownException e) {
            // "we'll give the points later"… but the shared transaction can no longer commit
        }
    }                                     // commit → UnexpectedRollbackException
    // @end

    @Transactional
    public void bookWithNestedLoyalty(String athlete) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        try {
            loyalty.addPointsNested(athlete); // back to the savepoint, the booking survives
        } catch (LoyaltyDownException e) {
            // fine: only the points were undone
        }
    }

    @Transactional
    public String bookAndIssueReceipt(String athlete) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        return strict.issueReceipt(athlete);   // MANDATORY: OK, there is a transaction
    }

    @Transactional
    public String bookAndExport(String athlete) {
        return strict.exportReport();          // NEVER: fails, there is a transaction
    }

    @Transactional
    public void bookWithSelfAudit(String athlete) {
        jdbc.update("INSERT INTO booking (athlete) VALUES (?)", athlete);
        this.selfAudit(athlete);               // REQUIRES_NEW ignored: no proxy in between
        throw new ClassFullException();
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void selfAudit(String athlete) {
        jdbc.update("INSERT INTO audit (message) VALUES (?)", "self audit " + athlete);
    }
}
