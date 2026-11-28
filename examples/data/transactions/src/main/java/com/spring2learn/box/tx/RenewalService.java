package com.spring2learn.box.tx;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RenewalService {
    private final MembershipRepository memberships;
    private final WalletRepository wallets;

    public RenewalService(MembershipRepository memberships, WalletRepository wallets) {
        this.memberships = memberships;
        this.wallets = wallets;
    }

    // @step:transactional
    @Transactional // the proxy opens a transaction, calls this method, then commits or rolls back
    public void renew(String athlete, int months, BigDecimal price) {
        memberships.extend(athlete, months);   // 1st write
        wallets.debit(athlete, price);         // 2nd write: may throw InsufficientFundsException
    }
    // @end

    // @step:checked
    @Transactional
    public void renewWithInvoice(String athlete, int months, BigDecimal price) throws InvoiceException {
        memberships.extend(athlete, months);
        wallets.debit(athlete, price);
        throw new InvoiceException("invoice printer offline"); // checked: the transaction COMMITS
    }
    // @end

    // @step:attributes
    @Transactional(readOnly = true,                    // a hint: no writes expected (drivers/ORMs may optimise)
                   isolation = Isolation.REPEATABLE_READ, // what concurrent transactions may see
                   timeout = 5)                        // seconds before the transaction is rolled back
    public String statement(String athlete) {
        return athlete + ": " + memberships.months(athlete) + " months, " + wallets.balance(athlete) + " EUR";
    }
    // @end

    /** ⚠ Pitfall: no @Transactional here, and this.renew() skips the proxy. */
    public void renewTwice(String athlete, int months, BigDecimal price) {
        this.renew(athlete, months, price);
        this.renew(athlete, months, price);
    }
}
