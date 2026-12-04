package ir.ac.store.modules.accounts.domain.repository;

import ir.ac.store.modules.accounts.domain.entity.User;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for User; no persistence technology crosses this boundary. */
public interface UserRepository {
    Optional<User> findById(UUID id);
    List<User> findAll();
    void save(User value);
}
