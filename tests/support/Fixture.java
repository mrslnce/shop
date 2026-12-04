package support;

import bootstrap.Shop;
import modules.accounts.api.AddressData;
import modules.accounts.api.AddressSnapshot;
import modules.accounts.api.Session;
import modules.catalog.api.CategoryResult;
import modules.catalog.api.ProductData;
import modules.ordering.api.OrderView;
import modules.payment.application.port.out.PaymentGateway;
import modules.payment.infrastructure.gateway.FakePaymentGateway;
import shared.kernel.Money;
import shared.kernel.Quantity;
import workflows.api.ProductView;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Fresh state per test; no files, network or shared mutable fixtures. */
public final class Fixture {
    public static final class MutableClock extends Clock {
        private Instant instant = Instant.parse("2026-10-31T08:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant, zone); }
        @Override public Instant instant() { return instant; }
        public void advanceSeconds(long seconds) { instant = instant.plusSeconds(seconds); }
    }

    public final MutableClock clock = new MutableClock();
    public final FakePaymentGateway gateway = new FakePaymentGateway();
    public final String[] recoveryCode = new String[1];
    public final Shop shop;
    public final Session admin;
    public final Session alice;
    public final Session bob;
    public final CategoryResult category;
    public final ProductView product;
    public final ProductView second;
    public final AddressSnapshot address;

    public Fixture() {
        this(null);
    }

    public Fixture(PaymentGateway provider) {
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

    public ProductData data(String name, String price) {
        return new ProductData(name, "Description", Money.of(price), "Brand", category.id(), List.of("image.png"));
    }

    public AddressData addressData(String label) {
        return new AddressData("Alice", "09111111111", "Iran", "Tehran", "University St", "1234567890", label, true);
    }

    public OrderView order(int quantity) {
        shop.carts.add(alice, product.id(), new Quantity(quantity));
        return shop.checkout.checkout(alice, address.id());
    }

    public OrderView paidOrder() {
        OrderView order = order(1);
        shop.payments.pay(alice, order.id());
        return shop.orders.detail(alice, order.id());
    }

    public int stock(UUID id) { return shop.products.detail(id).stock(); }
}
