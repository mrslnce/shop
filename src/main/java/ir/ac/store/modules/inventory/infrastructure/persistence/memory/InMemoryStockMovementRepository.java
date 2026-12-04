package ir.ac.store.modules.inventory.infrastructure.persistence.memory;

import ir.ac.store.modules.inventory.domain.entity.StockMovement;
import ir.ac.store.modules.inventory.domain.repository.StockMovementRepository;
import ir.ac.store.shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.UUID;

public final class InMemoryStockMovementRepository extends MemoryStore<UUID, StockMovement> implements StockMovementRepository {
    public InMemoryStockMovementRepository() { super(v -> v); }
    @Override public List<StockMovement> findAll() { return all(); }
    @Override public void save(StockMovement value) { put(value.id(), value); }
}
