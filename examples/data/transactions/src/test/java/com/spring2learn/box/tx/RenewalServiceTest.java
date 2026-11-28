package com.spring2learn.box.tx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

@SpringBootTest // no @Transactional on the test: we want to see real commits and rollbacks
class RenewalServiceTest {
    @Autowired RenewalService renewals;
    @Autowired MembershipRepository memberships;
    @Autowired WalletRepository wallets;
    @Autowired PlatformTransactionManager txManager;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        jdbc.update("UPDATE wallet SET balance = CASE athlete WHEN 'Ana' THEN 200 ELSE 50 END");
        jdbc.update("UPDATE membership SET months = 0");
    }

    // @step:infrastructure
    @Test
    void springBootWiresATransactionManagerAndAProxy() {
        assertThat(txManager).isInstanceOf(JdbcTransactionManager.class); // a DataSourceTransactionManager
        assertThat(AopUtils.isAopProxy(renewals)).isTrue();              // @Transactional ⇒ proxy
    }
    // @end

    // @step:rollback
    @Test
    void aRuntimeExceptionRollsBackBothWrites() {
        assertThatThrownBy(() -> renewals.renew("Leo", 1, new BigDecimal("79.00"))) // Leo has 50
            .isInstanceOf(InsufficientFundsException.class);

        assertThat(memberships.months("Leo")).isZero();                 // the extension was undone
        assertThat(wallets.balance("Leo")).isEqualByComparingTo("50");
    }
    // @end

    @Test
    void aSuccessfulRenewalCommitsBothWrites() {
        renewals.renew("Ana", 2, new BigDecimal("158.00"));
        assertThat(memberships.months("Ana")).isEqualTo(2);
        assertThat(wallets.balance("Ana")).isEqualByComparingTo("42");
    }

    // @step:checked-test
    @Test
    void aCheckedExceptionCommits() {
        assertThatThrownBy(() -> renewals.renewWithInvoice("Ana", 1, new BigDecimal("79.00")))
            .isInstanceOf(InvoiceException.class);

        assertThat(memberships.months("Ana")).isEqualTo(1);             // committed anyway!
        assertThat(wallets.balance("Ana")).isEqualByComparingTo("121");
    }
    // @end

    @Test
    void selfInvocationRunsWithoutATransaction() {
        assertThatThrownBy(() -> renewals.renewTwice("Ana", 1, new BigDecimal("150.00")))
            .isInstanceOf(InsufficientFundsException.class);
        assertThat(memberships.months("Ana")).isEqualTo(2);  // first renewal kept AND the second extension kept
        assertThat(wallets.balance("Ana")).isEqualByComparingTo("50");
    }

    @Test
    void theStatementRunsInAReadOnlyTransaction() {
        assertThat(renewals.statement("Ana")).isEqualTo("Ana: 0 months, 200.00 EUR");
    }
}
