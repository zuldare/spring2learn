package com.spring2learn.box.tx.before;

import com.spring2learn.box.tx.MembershipRepository;
import com.spring2learn.box.tx.WalletRepository;
import java.math.BigDecimal;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

// @step:manual
/** Before: begin, commit and rollback written by hand around two lines of business logic. */
public class ManualTxRenewalService {
    private final PlatformTransactionManager txManager;
    private final MembershipRepository memberships;
    private final WalletRepository wallets;

    public ManualTxRenewalService(PlatformTransactionManager tx, MembershipRepository m, WalletRepository w) {
        this.txManager = tx;
        this.memberships = m;
        this.wallets = w;
    }

    public void renew(String athlete, int months, BigDecimal price) {
        TransactionStatus tx = txManager.getTransaction(new DefaultTransactionDefinition()); // BEGIN
        try {
            memberships.extend(athlete, months);
            wallets.debit(athlete, price);
            txManager.commit(tx);                                                         // COMMIT
        } catch (RuntimeException e) {
            txManager.rollback(tx);                                                       // ROLLBACK
            throw e;
        }
    }
}
// @end
