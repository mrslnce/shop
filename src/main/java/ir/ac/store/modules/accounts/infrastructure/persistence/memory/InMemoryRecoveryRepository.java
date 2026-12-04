package ir.ac.store.modules.accounts.infrastructure.persistence.memory;

import ir.ac.store.modules.accounts.domain.repository.RecoveryRepository;
import ir.ac.store.modules.accounts.domain.valueobject.RecoveryChallenge;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.Optional;

public final class InMemoryRecoveryRepository extends MemoryStore<String, RecoveryChallenge> implements RecoveryRepository {
    public InMemoryRecoveryRepository() { super(v -> v); }
    @Override public Optional<RecoveryChallenge> findById(String id) { return get(id); }
    @Override public void save(RecoveryChallenge value) { put(value.identity(), value); }
    @Override public void deleteById(String id) { remove(id); }
}
