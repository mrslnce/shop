package ir.ac.store.modules.payment.domain.repository;

import ir.ac.store.modules.payment.domain.entity.PaymentAttempt;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for PaymentAttempt; no persistence technology crosses this boundary. */
public interface PaymentAttemptRepository {
    Optional<PaymentAttempt> findById(UUID id);
    List<PaymentAttempt> findAll();
    void save(PaymentAttempt value);
}
