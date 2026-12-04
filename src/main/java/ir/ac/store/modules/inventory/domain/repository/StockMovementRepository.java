package ir.ac.store.modules.inventory.domain.repository;

import ir.ac.store.modules.inventory.domain.entity.StockMovement;
import java.util.List;

/** Storage contract for StockMovement; no persistence technology crosses this boundary. */
public interface StockMovementRepository {
    List<StockMovement> findAll();
    void save(StockMovement value);
}
