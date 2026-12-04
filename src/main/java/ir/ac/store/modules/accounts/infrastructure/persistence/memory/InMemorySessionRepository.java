package ir.ac.store.modules.accounts.infrastructure.persistence.memory;

import ir.ac.store.modules.accounts.domain.repository.SessionRepository;
import ir.ac.store.modules.accounts.domain.valueobject.SessionRecord;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemorySessionRepository extends MemoryStore<UUID, SessionRecord> implements SessionRepository {
    public InMemorySessionRepository() { super(v -> v); }
    @Override public Optional<SessionRecord> findById(UUID id) { return get(id); }
    @Override public List<SessionRecord> findAll() { return all(); }
    @Override public void save(SessionRecord value) { put(value.token(), value); }
    @Override public void deleteById(UUID id) { remove(id); }
}
