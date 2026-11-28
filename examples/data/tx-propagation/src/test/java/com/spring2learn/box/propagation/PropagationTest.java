package com.spring2learn.box.propagation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.UnexpectedRollbackException;

@SpringBootTest
class PropagationTest {
    @Autowired BookingService bookings;
    @Autowired InvoiceService invoices;
    @Autowired StrictServices strict;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM booking");
        jdbc.update("DELETE FROM audit");
        jdbc.update("DELETE FROM points");
    }

    int count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void requiredJoinsTheCallerAndDiesWithIt() {
        assertThatThrownBy(() -> bookings.bookWithSharedAudit("Ana", true)).isInstanceOf(ClassFullException.class);
        assertThat(count("booking")).isZero();
        assertThat(count("audit")).isZero();                   // the audit line went down with the booking
    }

    // @step:requires-new-test
    @Test
    void requiresNewCommitsOnItsOwn() {
        assertThatThrownBy(() -> bookings.bookWithOwnAudit("Ana", true)).isInstanceOf(ClassFullException.class);
        assertThat(count("booking")).isZero();                 // outer transaction rolled back
        assertThat(count("audit")).isEqualTo(1);               // inner one had already committed
    }
    // @end

    // @step:rollback-only-test
    @Test
    void catchingAnInnerRequiredFailureIsNotEnough() {
        assertThatThrownBy(() -> bookings.bookIgnoringLoyalty("Ana"))
            .isInstanceOf(UnexpectedRollbackException.class);  // "marked as rollback-only"
        assertThat(count("booking")).isZero();
    }
    // @end

    @Test
    void nestedRollsBackToTheSavepoint() {
        bookings.bookWithNestedLoyalty("Ana");
        assertThat(count("booking")).isEqualTo(1);
        assertThat(count("points")).isZero();
    }

    // @step:strict-test
    @Test
    void mandatoryAndNeverCheckForATransaction() {
        assertThatThrownBy(() -> strict.issueReceipt("Ana"))
            .isInstanceOf(IllegalTransactionStateException.class);   // MANDATORY without one
        assertThat(bookings.bookAndIssueReceipt("Ana")).isEqualTo("receipt for Ana");
        assertThatThrownBy(() -> bookings.bookAndExport("Ana"))
            .isInstanceOf(IllegalTransactionStateException.class);   // NEVER inside one
        assertThat(strict.supports()).isFalse();                       // SUPPORTS, no caller transaction
        assertThat(strict.notSupported()).isFalse();
    }
    // @end

    @Test
    void rollbackForAndNoRollbackFor() {
        assertThatThrownBy(() -> invoices.bookAndInvoice("Ana")).isInstanceOf(InvoiceException.class);
        assertThat(count("booking")).isZero();                 // checked, but rollbackFor
        assertThatThrownBy(() -> invoices.bookWithWarning("Leo")).isInstanceOf(SoftWarningException.class);
        assertThat(count("booking")).isEqualTo(1);             // runtime, but noRollbackFor
    }

    // @step:self-test
    @Test
    void propagationNeedsTheProxyToo() {
        assertThatThrownBy(() -> bookings.bookWithSelfAudit("Ana")).isInstanceOf(ClassFullException.class);
        assertThat(count("audit")).isZero();                   // this.selfAudit() ran in the OUTER transaction
    }
    // @end
}
