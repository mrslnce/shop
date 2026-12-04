package ir.ac.store;

import ir.ac.store.bootstrap.Shop;
import ir.ac.store.modules.accounts.api.AddressData;
import ir.ac.store.modules.accounts.api.AddressSnapshot;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.catalog.api.CategoryResult;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.payment.application.port.out.PaymentGateway;
import ir.ac.store.modules.payment.infrastructure.gateway.FakePaymentGateway;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.workflows.api.ProductView;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Fresh state per test; no files, network or shared mutable fixtures. */
final class Fixture {
    static final class MutableClock extends Clock {
        private Instant instant = Instant.parse("2026-10-31T08:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant, zone); }
        @Override public Instant instant() { return instant; }
        void advanceSeconds(long seconds) { instant = instant.plusSeconds(seconds); }
    }

    final MutableClock clock = new MutableClock();
    final FakePaymentGateway gateway = new FakePaymentGateway();
    final String[] recoveryCode = new String[1];
    final Shop shop;
    final Session admin;
    final Session alice;
    final Session bob;
    final CategoryResult category;
    final ProductView product;
    final ProductView second;
    final AddressSnapshot address;

    Fixture() {
        this(null);
    }

    Fixture(PaymentGateway provider) {
        shop = new Shop(clock, provider == null ? gateway : provider,
                (identity, code) -> recoveryCode[0] = code, 1000);
        shop.auth.bootstrapAdmin("admin@example.com", "admin-pass");
        admin = shop.auth.login("admin@example.com", "admin-pass");
        shop.auth.register("alice@example.com", "alice-pass");
        alice = shop.auth.login("alice@example.com", "alice-pass");
        shop.users.editProfile(alice, "Alice", "alice@example.com");
        shop.auth.register("09123456789", "bob-pass");
        bob = shop.auth.login("09123456789", "bob-pass");
        category = shop.catalog.addCategory(admin, "Computers", true);
        product = shop.products.create(admin, data("Laptop", "100.50"), 5);
        clock.advanceSeconds(1);
        second = shop.products.create(admin, data("Keyboard", "20"), 8);
        address = shop.users.addAddress(alice, addressData("House"));
    }

    ProductData data(String name, String price) {
        return new ProductData(name, "Description", Money.of(price), "Brand", category.id(), List.of("image.png"));
    }

    AddressData addressData(String label) {
        return new AddressData("Alice", "09111111111", "Iran", "Tehran", "University St", "1234567890", label, true);
    }

    OrderView order(int quantity) {
        shop.carts.add(alice, product.id(), new Quantity(quantity));
        return shop.checkout.checkout(alice, address.id());
    }

    OrderView paidOrder() {
        OrderView order = order(1);
        shop.payments.pay(alice, order.id());
        return shop.orders.detail(alice, order.id());
    }

    int stock(UUID id) { return shop.products.detail(id).stock(); }
}
