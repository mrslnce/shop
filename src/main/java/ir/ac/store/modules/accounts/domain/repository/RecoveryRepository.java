package ir.ac.store.modules.accounts.domain.repository;

import ir.ac.store.modules.accounts.domain.valueobject.RecoveryChallenge;
import java.util.Optional;

/** Storage contract for RecoveryChallenge; no persistence technology crosses this boundary. */
public interface RecoveryRepository {
    Optional<RecoveryChallenge> findById(String id);
    void save(RecoveryChallenge value);
    void deleteById(String id);
}
