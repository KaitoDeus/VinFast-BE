package com.vinfast.domain.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Periodic reconciliation job expiring abandoned PENDING gateway transactions.
 */
@Service
@Slf4j
public class PaymentReconciliationService {

    private final PaymentTransactionRepository txnRepository;
    private final long pendingTtlMinutes;

    public PaymentReconciliationService(
            PaymentTransactionRepository txnRepository,
            @Value("${app.payment.pending-ttl-minutes:60}") long pendingTtlMinutes) {
        this.txnRepository = txnRepository;
        this.pendingTtlMinutes = Math.max(5, pendingTtlMinutes);
    }

    @Scheduled(cron = "${app.payment.reconcile-cron:0 */15 * * * *}")
    @Transactional
    public int reconcileStalePendingTransactions() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(pendingTtlMinutes);
        List<PaymentTransaction> recent = txnRepository.findTop50ByOrderByCreatedAtDesc();
        int expired = 0;

        for (PaymentTransaction txn : recent) {
            if ("PENDING".equalsIgnoreCase(txn.getStatus())
                    && txn.getCreatedAt() != null
                    && txn.getCreatedAt().isBefore(cutoff)) {
                txn.setStatus("EXPIRED");
                txnRepository.save(txn);
                expired++;
            }
        }

        if (expired > 0) {
            log.info("Payment reconciliation expired {} stale PENDING transaction(s) older than {} minutes",
                    expired, pendingTtlMinutes);
        }
        return expired;
    }
}
