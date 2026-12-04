package modules.accounts.infrastructure.persistence.memory;

import modules.accounts.domain.repository.RecoveryRepository;
import modules.accounts.domain.valueobject.RecoveryChallenge;
import shared.infrastructure.memory.MemoryStore;
import java.util.Optional;

public final class InMemoryRecoveryRepository extends MemoryStore<String, RecoveryChallenge> implements RecoveryRepository {
    public InMemoryRecoveryRepository() { super(v -> v); }
    @Override public Optional<RecoveryChallenge> findById(String id) { return get(id); }
    @Override public void save(RecoveryChallenge value) { put(value.identity(), value); }
    @Override public void deleteById(String id) { remove(id); }
}
