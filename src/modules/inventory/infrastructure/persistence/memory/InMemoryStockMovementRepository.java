package modules.inventory.infrastructure.persistence.memory;

import modules.inventory.domain.entity.StockMovement;
import modules.inventory.domain.repository.StockMovementRepository;
import shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.UUID;

public final class InMemoryStockMovementRepository extends MemoryStore<UUID, StockMovement> implements StockMovementRepository {
    public InMemoryStockMovementRepository() { super(v -> v); }
    @Override public List<StockMovement> findAll() { return all(); }
    @Override public void save(StockMovement value) { put(value.id(), value); }
}
