package ir.ac.store.modules.accounts.domain.repository;

import ir.ac.store.modules.accounts.domain.valueobject.SessionRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for SessionRecord; no persistence technology crosses this boundary. */
public interface SessionRepository {
    Optional<SessionRecord> findById(UUID id);
    List<SessionRecord> findAll();
    void save(SessionRecord value);
    void deleteById(UUID id);
}
