package com.vinfast.domain.payment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentReconciliationServiceTest {

    @Mock
    private PaymentTransactionRepository txnRepository;

    @Test
    void reconcileStalePendingTransactions_expiresOnlyOldPending() {
        PaymentTransaction stale = PaymentTransaction.builder()
                .txnRef("STALE-1")
                .status("PENDING")
                .amount(new BigDecimal("1000000"))
                .createdAt(LocalDateTime.now().minusMinutes(120))
                .build();
        PaymentTransaction fresh = PaymentTransaction.builder()
                .txnRef("FRESH-1")
                .status("PENDING")
                .amount(new BigDecimal("1000000"))
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .build();
        PaymentTransaction paid = PaymentTransaction.builder()
                .txnRef("PAID-1")
                .status("SUCCEEDED")
                .amount(new BigDecimal("1000000"))
                .createdAt(LocalDateTime.now().minusMinutes(180))
                .build();

        when(txnRepository.findTop50ByOrderByCreatedAtDesc()).thenReturn(List.of(stale, fresh, paid));

        PaymentReconciliationService service = new PaymentReconciliationService(txnRepository, 60);
        int expired = service.reconcileStalePendingTransactions();

        assertThat(expired).isEqualTo(1);
        assertThat(stale.getStatus()).isEqualTo("EXPIRED");
        assertThat(fresh.getStatus()).isEqualTo("PENDING");
        assertThat(paid.getStatus()).isEqualTo("SUCCEEDED");
        verify(txnRepository).save(stale);
    }
}
