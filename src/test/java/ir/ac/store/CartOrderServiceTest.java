package ir.ac.store;

import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.ordering.api.ShippingAddressSnapshot;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.ShopException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CartOrderServiceTest {
    private Fixture f;
    @BeforeEach void setup() { f = new Fixture(); }

    @Test @DisplayName("US-15 US-16 DS-12 DS-30: duplicate product merges and trusted pricing")
    void additionMergesAndPricesAreTrusted() {
        f.shop.carts.add(f.alice, f.product.id(), new Quantity(1));
        var cart = f.shop.carts.add(f.alice, f.product.id(), new Quantity(2));
        assertEquals(1, cart.lines().size());
        assertEquals(3, cart.units());
        assertEquals(Money.of("301.5"), cart.total());
        assertEquals(5, f.stock(f.product.id()));
        assertTrue(f.shop.carts.view(f.bob).lines().isEmpty());
        assertThrows(ShopException.class, () -> f.shop.carts.add(f.alice, f.product.id(), new Quantity(3)));
        assertEquals(3, f.shop.carts.view(f.alice).units());
    }

    @Test @DisplayName("US-17 US-18 US-19 DS-13 DS-14 DS-15: quantity, removal and clear")
    void editingAndClearingCart() {
        f.shop.carts.add(f.alice, f.product.id(), new Quantity(1));
        f.shop.carts.changeQuantity(f.alice, f.product.id(), new Quantity(5));
        assertThrows(ShopException.class, () -> f.shop.carts.changeQuantity(f.alice, f.product.id(), new Quantity(6)));
        assertThrows(ShopException.class, () -> f.shop.carts.remove(f.bob, f.product.id()));
        f.shop.carts.remove(f.alice, f.product.id());
        assertEquals(Money.ZERO, f.shop.carts.view(f.alice).total());
        assertThrows(ShopException.class, () -> f.shop.carts.remove(f.alice, f.product.id()));
        f.shop.carts.add(f.alice, f.second.id(), new Quantity(1));
        f.shop.carts.clear(f.alice);
        assertEquals(0, f.shop.carts.view(f.alice).units());
        assertEquals(Money.ZERO, f.shop.carts.view(f.alice).total());
    }

    @Test @DisplayName("US-20 US-21 US-22 DS-16: checkout validates and snapshots trusted totals")
    void checkoutSnapshot() {
        f.shop.carts.add(f.alice, f.product.id(), new Quantity(2));
        var order = f.shop.checkout.checkout(f.alice, f.address.id());
        assertEquals(Money.of("201"), order.total());
        assertEquals(OrderStatus.UNPAID, order.status());
        var a = f.address.data();
        assertEquals(new ShippingAddressSnapshot(a.recipient(), a.phone(), a.country(), a.city(), a.street(),
                a.postalCode(), a.label(), a.defaultAddress()), order.shippingAddress());
        assertTrue(f.shop.carts.view(f.alice).lines().isEmpty());
        assertEquals(5, f.stock(f.product.id()));
        assertThrows(UnsupportedOperationException.class, () -> order.lines().clear());
    }

    @Test @DisplayName("US-20 DS-31: insufficient stock cannot partly create an order")
    void checkoutFailureIsAtomic() {
        f.shop.carts.add(f.alice, f.product.id(), new Quantity(5));
        f.shop.carts.add(f.alice, f.second.id(), new Quantity(1));
        f.shop.inventory.adjust(f.admin, f.product.id(), -1);
        assertEquals(ShopException.Code.OUT_OF_STOCK,
                assertThrows(ShopException.class, () -> f.shop.checkout.checkout(f.alice, f.address.id())).code());
        assertEquals(2, f.shop.carts.view(f.alice).lines().size());
        assertTrue(f.shop.orders.mine(f.alice).isEmpty());
        assertEquals(8, f.stock(f.second.id()));
    }

    @Test void emptyCartAndAnotherCustomersAddressAreRejected() {
        assertThrows(ShopException.class, () -> f.shop.checkout.checkout(f.alice, f.address.id()));
        f.shop.carts.add(f.bob, f.product.id(), new Quantity(1));
        assertThrows(ShopException.class, () -> f.shop.checkout.checkout(f.bob, f.address.id()));
        assertEquals(1, f.shop.carts.view(f.bob).units());
        assertTrue(f.shop.orders.mine(f.bob).isEmpty());
    }

    @Test @DisplayName("US-26 US-27 DS-18: personal order history and ownership")
    void personalOrderHistory() {
        var order = f.order(1);
        assertEquals(order.id(), f.shop.orders.mine(f.alice).getFirst().id());
        assertTrue(f.shop.orders.mine(f.bob).isEmpty());
        assertThrows(ShopException.class, () -> f.shop.orders.detail(f.bob, order.id()));
        assertThrows(ShopException.class, () -> f.shop.orders.detail(f.alice, UUID.randomUUID()));
    }

    @Test @DisplayName("US-35 DS-25: historical order contents survive catalog/address changes")
    void historicalDataIsStable() {
        var order = f.paidOrder();
        f.shop.catalog.edit(f.admin, f.product.id(), f.data("Changed", "900"));
        f.shop.catalog.deactivate(f.admin, f.product.id());
        f.shop.users.editAddress(f.alice, f.address.id(), f.addressData("Changed address"));
        f.shop.users.deleteAddress(f.alice, f.address.id());
        var historical = f.shop.orders.detail(f.alice, order.id());
        assertEquals("Laptop", historical.lines().getFirst().productName());
        assertEquals(Money.of("100.5"), historical.total());
        assertEquals("House", historical.shippingAddress().label());
    }

    @Test @DisplayName("US-36 DS-26: administrative order filtering and role checks")
    void adminFiltering() {
        f.paidOrder();
        var unpaid = f.order(1);
        assertEquals(2, f.shop.orders.all(f.admin, null).size());
        assertEquals(1, f.shop.orders.all(f.admin, OrderStatus.PAID).size());
        assertEquals(unpaid.id(), f.shop.orders.all(f.admin, OrderStatus.UNPAID).getFirst().id());
        assertEquals(unpaid.id(), f.shop.orders.adminDetail(f.admin, unpaid.id()).id());
        assertThrows(ShopException.class, () -> f.shop.orders.all(f.alice, null));
        assertThrows(ShopException.class, () -> f.shop.orders.adminDetail(f.bob, unpaid.id()));
    }
}
