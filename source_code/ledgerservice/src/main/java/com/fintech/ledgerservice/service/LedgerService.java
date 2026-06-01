package com.fintech.ledgerservice.service;

import com.fintech.ledgerservice.config.LedgerConfig;
import com.fintech.ledgerservice.dto.PaymentSuccessEvent;
import com.fintech.ledgerservice.entity.Account;
import com.fintech.ledgerservice.entity.LedgerEntry;
import com.fintech.ledgerservice.exception.InsufficientFundsException;
import com.fintech.ledgerservice.repository.AccountRepository;
import com.fintech.ledgerservice.repository.LedgerRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class LedgerService {
    private final LedgerRepository ledgerRepo;
    private final AccountRepository accountRepo;
    private final LedgerConfig config;

    public LedgerService(LedgerRepository ledgerRepo, AccountRepository accountRepo, LedgerConfig config) {
        this.ledgerRepo = ledgerRepo;
        this.accountRepo = accountRepo;
        this.config = config;
    }

    @Transactional
    public void processLedger(PaymentSuccessEvent event) {
        try {
            createEntriesAndUpdateBalance(event);
        } catch (DataIntegrityViolationException ex) {
            // Duplicate event → already processed
            return;
        }
    }
    private void createEntriesAndUpdateBalance(PaymentSuccessEvent event){
        Account account = accountRepo.findById(event.getUserId())
                .orElseGet(() -> {
                    Account acc = new Account();
                    acc.setUserId(event.getUserId());
                    acc.setBalance(BigDecimal.ZERO);
                    acc.setCreatedAt(LocalDateTime.now());
                    acc.setUpdatedAt(LocalDateTime.now());
                    return acc;
                });

        if (account.getBalance().compareTo(event.getAmount()) < 0){
            throw new InsufficientFundsException("Balance too low");
        }
        // 2. Create DEBIT entry (user pays)
        LedgerEntry debit = new LedgerEntry();
        debit.setUserId(event.getUserId());
        debit.setOrderId(event.getOrderId());
        debit.setAmount(event.getAmount());
        debit.setType("DEBIT");
        debit.setReferenceType("PAYMENT");
        debit.setReferenceId(event.getPaymentId().toString());

        // 3. Create CREDIT entry (system receives)
        LedgerEntry credit = new LedgerEntry();
        credit.setUserId(config.getSystemAccountId());
        credit.setOrderId(event.getOrderId());
        credit.setAmount(event.getAmount());
        credit.setType("CREDIT");
        credit.setReferenceType("PAYMENT");
        credit.setReferenceId(event.getPaymentId().toString());

        ledgerRepo.save(debit);
        ledgerRepo.save(credit);

        // 4. Update balance
        account.setBalance(account.getBalance().subtract(event.getAmount()));
        account.setUpdatedAt(LocalDateTime.now());

        accountRepo.save(account);
    }

}
