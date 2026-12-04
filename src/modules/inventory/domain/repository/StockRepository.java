package modules.inventory.domain.repository;

import modules.inventory.domain.entity.StockItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract for StockItem; no persistence technology crosses this boundary. */
public interface StockRepository {
    Optional<StockItem> findById(UUID id);
    List<StockItem> findAll();
    void save(StockItem value);
}
