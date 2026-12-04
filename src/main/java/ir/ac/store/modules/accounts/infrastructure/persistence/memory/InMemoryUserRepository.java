package ir.ac.store.modules.accounts.infrastructure.persistence.memory;

import ir.ac.store.modules.accounts.domain.entity.User;
import ir.ac.store.modules.accounts.domain.repository.UserRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryUserRepository extends MemoryStore<UUID, User> implements UserRepository {
    public InMemoryUserRepository() { super(User::copy); }
    @Override public Optional<User> findById(UUID id) { return get(id); }
    @Override public List<User> findAll() { return all(); }
    @Override public void save(User value) { put(value.id(), value); }
}
