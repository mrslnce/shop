package ir.ac.store.workflows.application.usecase;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.inventory.api.StockRequest;
import ir.ac.store.modules.ordering.api.CreateOrderCommand;
import ir.ac.store.modules.ordering.api.OrderLineSnapshot;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.ordering.api.ShippingAddressSnapshot;
import ir.ac.store.shared.kernel.ShopException;
import ir.ac.store.workflows.api.CheckoutApi;
import ir.ac.store.workflows.application.port.out.AccountsPort;
import ir.ac.store.workflows.application.port.out.CartPort;
import ir.ac.store.workflows.application.port.out.CatalogPort;
import ir.ac.store.workflows.application.port.out.InventoryPort;
import ir.ac.store.workflows.application.port.out.OrderingPort;
import ir.ac.store.workflows.application.port.out.UnitOfWork;
import java.util.UUID;

public final class CheckoutUseCase implements CheckoutApi {
    private final AccountsPort accounts;
    private final CartPort carts;
    private final CatalogPort catalog;
    private final InventoryPort inventory;
    private final OrderingPort orders;
    private final UnitOfWork unitOfWork;
    public CheckoutUseCase(AccountsPort accounts, CartPort carts, CatalogPort catalog, InventoryPort inventory,
                           OrderingPort orders, UnitOfWork unitOfWork) {
        this.accounts = accounts; this.carts = carts; this.catalog = catalog; this.inventory = inventory;
        this.orders = orders; this.unitOfWork = unitOfWork;
    }
    @Override public OrderView checkout(Session session, UUID addressId) {
        return unitOfWork.execute(() -> {
            var address = accounts.address(session, addressId).data();
            var cart = carts.snapshot(session);
            if (cart.lines().isEmpty()) { throw new ShopException(ShopException.Code.EMPTY_CART, "Your cart is empty."); }
            var lines = cart.lines().stream().map(line -> {
                var product = catalog.detail(line.productId());
                if (!product.active()) { throw new ShopException(ShopException.Code.NOT_PAYABLE, "Inactive products cannot be purchased."); }
                return new OrderLineSnapshot(product.id(), product.data().name(), product.data().price(), line.quantity());
            }).toList();
            inventory.requireAvailable(lines.stream().map(l -> new StockRequest(l.productId(), l.quantity())).toList());
            var snapshot = new ShippingAddressSnapshot(address.recipient(), address.phone(), address.country(), address.city(),
                    address.street(), address.postalCode(), address.label(), address.defaultAddress());
            OrderView order = orders.create(session, new CreateOrderCommand(lines, snapshot));
            carts.clear(session);
            return order;
        });
    }
}
