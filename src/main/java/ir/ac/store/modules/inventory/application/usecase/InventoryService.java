package ir.ac.store.modules.inventory.application.usecase;

import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.inventory.api.InventoryApi;
import ir.ac.store.modules.inventory.api.StockMovementResult;
import ir.ac.store.modules.inventory.api.StockRequest;
import ir.ac.store.modules.inventory.api.StockSnapshot;
import ir.ac.store.modules.inventory.application.port.out.AccessControlPort;
import ir.ac.store.modules.inventory.domain.entity.StockItem;
import ir.ac.store.modules.inventory.domain.entity.StockMovement;
import ir.ac.store.modules.inventory.domain.repository.StockMovementRepository;
import ir.ac.store.modules.inventory.domain.repository.StockRepository;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class InventoryService implements InventoryApi {
    private final StockRepository stocks;
    private final StockMovementRepository movements;
    private final AccessControlPort access;
    private final Clock clock;
    public InventoryService(StockRepository stocks, StockMovementRepository movements, AccessControlPort access, Clock clock) {
        this.stocks = stocks; this.movements = movements; this.access = access; this.clock = clock;
    }
    @Override public void initialize(Session session, UUID productId, int quantity) {
        access.authenticate(session, Role.ADMIN);
        if (stocks.findById(productId).isPresent()) { throw new ShopException(ShopException.Code.DUPLICATE, "Stock has already been initialized."); }
        stocks.save(new StockItem(productId, quantity));
    }
    @Override public StockSnapshot stock(UUID productId) { StockItem item = item(productId); return new StockSnapshot(productId, item.quantity()); }
    @Override public StockSnapshot adjust(Session session, UUID productId, int delta) {
        UUID actor = access.authenticate(session, Role.ADMIN).id();
        Rules.check(delta != 0, "Stock adjustment must not be zero.");
        StockItem item = item(productId); item.adjust(delta);
        movements.save(new StockMovement(UUID.randomUUID(), productId, delta, item.quantity(), actor, null, clock.instant()));
        stocks.save(item); return new StockSnapshot(productId, item.quantity());
    }
    @Override public void requireAvailable(List<StockRequest> lines) {
        checked(lines).forEach(line -> item(line.productId()).requireAvailable(line.quantity()));
    }
    @Override public void deduct(Session session, UUID orderId, List<StockRequest> lines) {
        UUID actor = access.authenticate(session, Role.CUSTOMER).id(); Rules.required(orderId, "Order");
        List<StockRequest> checked = checked(lines);
        if (movements.findAll().stream().anyMatch(m -> orderId.equals(m.orderId()))) {
            throw new ShopException(ShopException.Code.NOT_PAYABLE, "Stock has already been deducted for this order.");
        }
        requireAvailable(checked);
        for (StockRequest line : checked) {
            StockItem item = item(line.productId()); item.adjust(-line.quantity().value());
            stocks.save(item);
            movements.save(new StockMovement(UUID.randomUUID(), line.productId(), -line.quantity().value(), item.quantity(), actor, orderId, clock.instant()));
        }
    }
    @Override public List<StockMovementResult> history(Session session) {
        access.authenticate(session, Role.ADMIN);
        return movements.findAll().stream().map(m -> new StockMovementResult(m.id(), m.productId(), m.delta(), m.resultingStock(), m.actorId(), m.orderId(), m.createdAt())).toList();
    }
    private List<StockRequest> checked(List<StockRequest> lines) {
        List<StockRequest> copy = List.copyOf(Rules.required(lines, "Lines"));
        Rules.check(copy.stream().map(StockRequest::productId).distinct().count() == copy.size(), "Duplicate products are not allowed.");
        return copy;
    }
    private StockItem item(UUID productId) {
        return stocks.findById(productId).orElseThrow(() -> new ShopException(ShopException.Code.NOT_FOUND, "Product stock was not found."));
    }
}
