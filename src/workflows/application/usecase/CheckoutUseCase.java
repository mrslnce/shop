package workflows.application.usecase;

import modules.accounts.api.Session;
import modules.inventory.api.StockRequest;
import modules.ordering.api.CreateOrderCommand;
import modules.ordering.api.OrderLineSnapshot;
import modules.ordering.api.OrderView;
import modules.ordering.api.ShippingAddressSnapshot;
import shared.kernel.ShopException;
import workflows.api.CheckoutApi;
import workflows.application.port.out.AccountsPort;
import workflows.application.port.out.CartPort;
import workflows.application.port.out.CatalogReadPort;
import workflows.application.port.out.StockAvailabilityPort;
import workflows.application.port.out.OrderCreationPort;
import workflows.application.port.out.UnitOfWork;
import java.util.UUID;

public final class CheckoutUseCase implements CheckoutApi {
    private final AccountsPort accounts;
    private final CartPort carts;
    private final CatalogReadPort catalog;
    private final StockAvailabilityPort inventory;
    private final OrderCreationPort orders;
    private final UnitOfWork unitOfWork;
    public CheckoutUseCase(AccountsPort accounts, CartPort carts, CatalogReadPort catalog, StockAvailabilityPort inventory,
                           OrderCreationPort orders, UnitOfWork unitOfWork) {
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
