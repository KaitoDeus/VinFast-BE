package com.vinfast.domain.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByTxnRef(String txnRef);
    List<PaymentTransaction> findTop50ByOrderByCreatedAtDesc();
    List<PaymentTransaction> findByTargetTypeAndTargetIdOrderByCreatedAtDesc(String targetType, Long targetId);
}
