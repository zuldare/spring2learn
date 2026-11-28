package com.spring2learn.box.tx;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

// @step:programmatic
@Service
public class ProgrammaticRenewalService {
    private final TransactionTemplate tx;         // auto-configured by Spring Boot
    private final MembershipRepository memberships;
    private final WalletRepository wallets;

    public ProgrammaticRenewalService(TransactionTemplate tx, MembershipRepository m, WalletRepository w) {
        this.tx = tx;
        this.memberships = m;
        this.wallets = w;
    }

    public boolean tryRenew(String athlete, int months, BigDecimal price) {
        return tx.execute(status -> {             // BEGIN … COMMIT around the lambda
            memberships.extend(athlete, months);
            if (wallets.balance(athlete).compareTo(price) < 0) {
                status.setRollbackOnly();         // roll back WITHOUT throwing
                return false;
            }
            wallets.debit(athlete, price);
            return true;
        });
    }
}
// @end
