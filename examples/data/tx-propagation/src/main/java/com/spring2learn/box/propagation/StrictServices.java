package com.spring2learn.box.propagation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class StrictServices {

    // @step:strict
    @Transactional(propagation = Propagation.MANDATORY) // must be called inside a transaction
    public String issueReceipt(String athlete) {
        return "receipt for " + athlete;
    }

    @Transactional(propagation = Propagation.NEVER)     // must NOT be called inside one
    public String exportReport() {
        return "report";
    }

    @Transactional(propagation = Propagation.SUPPORTS)  // joins if there is one, else runs without
    public boolean supports() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED) // suspends any transaction
    public boolean notSupported() {
        return TransactionSynchronizationManager.isActualTransactionActive();
    }
    // @end
}
