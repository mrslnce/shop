package ir.ac.store.modules.payment.infrastructure.persistence.memory;

import ir.ac.store.modules.payment.domain.entity.PaymentAttempt;
import ir.ac.store.modules.payment.domain.repository.PaymentAttemptRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryPaymentAttemptRepository extends MemoryStore<UUID, PaymentAttempt> implements PaymentAttemptRepository {
    public InMemoryPaymentAttemptRepository() { super(PaymentAttempt::copy); }
    @Override public Optional<PaymentAttempt> findById(UUID id) { return get(id); }
    @Override public List<PaymentAttempt> findAll() { return all(); }
    @Override public void save(PaymentAttempt value) { put(value.id(), value); }
}
