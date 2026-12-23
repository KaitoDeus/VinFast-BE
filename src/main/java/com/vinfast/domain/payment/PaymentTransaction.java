package com.vinfast.domain.payment;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "txn_ref", unique = true, nullable = false, length = 80)
    private String txnRef;

    @Column(nullable = false, length = 20)
    private String gateway; // VNPAY, MOMO, STRIPE

    @Column(name = "target_type", nullable = false, length = 20)
    private String targetType; // INVOICE, PREORDER

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "target_code", length = 60)
    private String targetCode;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    @Builder.Default
    private String currency = "VND";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "PENDING"; // PENDING, SUCCEEDED, FAILED, CANCELLED

    @Column(name = "gateway_txn_id", length = 120)
    private String gatewayTxnId;

    @Column(name = "payment_url", columnDefinition = "TEXT")
    private String paymentUrl;

    @Column(name = "signature_valid")
    private Boolean signatureValid;

    @Column(name = "sandbox_mode", nullable = false)
    @Builder.Default
    private Boolean sandboxMode = true;

    @Column(name = "raw_callback", columnDefinition = "TEXT")
    private String rawCallback;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
