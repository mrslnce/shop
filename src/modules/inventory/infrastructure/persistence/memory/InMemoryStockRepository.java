package modules.inventory.infrastructure.persistence.memory;

import modules.inventory.domain.entity.StockItem;
import modules.inventory.domain.repository.StockRepository;
import shared.infrastructure.memory.MemoryStore;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryStockRepository extends MemoryStore<UUID, StockItem> implements StockRepository {
    public InMemoryStockRepository() { super(StockItem::copy); }
    @Override public Optional<StockItem> findById(UUID id) { return get(id); }
    @Override public List<StockItem> findAll() { return all(); }
    @Override public void save(StockItem value) { put(value.productId(), value); }
}
