package ir.ac.store.presentation.cli;

import ir.ac.store.bootstrap.Shop;
import ir.ac.store.modules.accounts.api.AddressData;
import ir.ac.store.modules.accounts.api.AddressSnapshot;
import ir.ac.store.modules.accounts.api.Profile;
import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.cart.api.CartView;
import ir.ac.store.modules.cart.api.PricedLine;
import ir.ac.store.modules.catalog.api.CategoryResult;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.feedback.api.Score;
import ir.ac.store.modules.ordering.api.OrderLineSnapshot;
import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.ordering.api.ShippingAddressSnapshot;
import ir.ac.store.modules.payment.api.PaymentSimulator;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.api.PaymentView;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.ShopException;
import ir.ac.store.workflows.api.ProductDetails;
import ir.ac.store.workflows.api.ProductQuery;
import ir.ac.store.workflows.api.ProductView;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Presentation only: every permission and business rule is enforced again by services. */
public final class ShopCli {
    private final Shop shop;
    private final PaymentSimulator gateway;
    private final ConsoleInput io;
    private Session session;
    private boolean running = true;

    public ShopCli(Shop shop, PaymentSimulator gateway, ConsoleInput io) {
        this.shop = shop; this.gateway = gateway; this.io = io;
    }

    public void run() {
        while (running) {
            try {
                if (session == null) { guest(); }
                else if (shop.auth.current(session).role() == Role.ADMIN) { admin(); }
                else { customer(); }
            } catch (ShopException ex) {
                io.println("Error [" + ex.code() + "]: " + ex.getMessage());
                if (ex.code() == ShopException.Code.UNAUTHENTICATED) { session = null; }
            } catch (ConsoleInput.EndOfInput ex) { running = false; }
        }
        io.println("Goodbye.");
    }

    private void guest() {
        io.println("\nGuest | 1 Register | 2 Log in | 3 Products | 4 Search and filter | 5 Product details | 6 Request password recovery | 7 Reset password | 0 Exit");
        switch (io.integer("Choice")) {
            case 0 -> running = false;
            case 1 -> {
                String identity = io.line("Email or mobile number");
                shop.auth.register(identity, io.password("Password"));
                io.println("Account created. You can now log in.");
            }
            case 2 -> {
                String identity = io.line("Email or mobile number");
                session = shop.auth.login(identity, io.password("Password"));
                io.println("Logged in successfully.");
            }
            case 3 -> showProducts(shop.browsing.search(ProductQuery.all()));
            case 4 -> search();
            case 5 -> showDetails(selectProduct().id());
            case 6 -> { shop.auth.requestRecovery(io.line("Registered email or mobile number")); io.println("Code sent through the demo recovery channel."); }
            case 7 -> {
                String identity = io.line("Email or mobile number");
                String code = io.digits(io.line("Recovery code"));
                shop.auth.resetPassword(identity, code, io.password("New password"));
                io.println("Password changed. Please log in again.");
            }
            default -> invalidChoice();
        }
    }

    private void customer() {
        io.println("\nCustomer | 1 Products | 2 Search | 3 Product details | 4 Profile | 5 Edit profile | 6 Addresses | 7 Cart | 8 Checkout | 9 Orders | 10 Pay | 11 Payment history | 12 Review | 13 Rate | 14 Confirm payment again | 0 Log out");
        switch (io.integer("Choice")) {
            case 0 -> logout();
            case 1 -> showProducts(shop.browsing.search(ProductQuery.all()));
            case 2 -> search();
            case 3 -> showDetails(selectProduct().id());
            case 4 -> showProfile();
            case 5 -> editProfile();
            case 6 -> addresses();
            case 7 -> cart();
            case 8 -> checkout();
            case 9 -> showOrder(selectOrder(false));
            case 10 -> pay();
            case 11 -> paymentHistory(false);
            case 12 -> {
                UUID product = selectReviewProduct();
                shop.feedback.review(session, product, io.line("Review text"));
                io.println("Review submitted.");
            }
            case 13 -> {
                UUID product = selectReviewProduct();
                shop.feedback.rate(session, product, new Score(io.integer("Rating from 1 to 5")));
                io.println("Rating submitted.");
            }
            case 14 -> paymentHistory(true);
            default -> invalidChoice();
        }
    }

    private void admin() {
        io.println("\nAdministrator | 1 Products and stock | 2 Create product | 3 Edit product | 4 Deactivate product | 5 Adjust stock | 6 Stock history | 7 Orders | 8 Add category | 9 Profile | 0 Log out");
        switch (io.integer("Choice")) {
            case 0 -> logout();
            case 1 -> showProducts(shop.products.inventory(session));
            case 2 -> {
                ProductData data = productData();
                shop.products.create(session, data, io.integer("Initial stock"));
                io.println("Product created.");
            }
            case 3 -> {
                UUID id = selectAdminProduct().id();
                shop.catalog.edit(session, id, productData());
                io.println("Product details updated. Use option 5 to adjust stock.");
            }
            case 4 -> { shop.catalog.deactivate(session, selectAdminProduct().id()); io.println("Product deactivated."); }
            case 5 -> {
                UUID id = selectAdminProduct().id();
                shop.inventory.adjust(session, id, io.integer("Stock adjustment; positive to increase, negative to decrease"));
                io.println("Stock and history updated.");
            }
            case 6 -> shop.inventory.history(session).forEach(m -> io.println(
                    m.createdAt() + " | Product: " + m.productId() + " | Change: " + m.delta() + " | Stock: " + m.resultingStock()));
            case 7 -> adminOrders();
            case 8 -> {
                shop.catalog.addCategory(session, io.line("Category name"), true);
                io.println("Category created.");
            }
            case 9 -> showProfile();
            default -> invalidChoice();
        }
    }

    private void logout() { shop.auth.logout(session); session = null; io.println("Logged out."); }

    private void showProfile() {
        Profile p = shop.users.profile(session);
        io.println(p.fullName() + " | " + p.identity() + " | " + p.role());
    }

    private void editProfile() {
        shop.users.editProfile(session, io.line("Full name"), io.line("Email or mobile number"));
        io.println("Profile updated.");
    }

    private void addresses() {
        List<AddressSnapshot> existing = shop.users.addresses(session);
        existing.forEach(a -> io.println(addressLabel(a)));
        io.println("Addresses | 1 Add | 2 Edit | 3 Delete | 0 Back");
        switch (io.integer("Choice")) {
            case 0 -> { return; }
            case 1 -> shop.users.addAddress(session, addressData());
            case 2 -> {
                UUID id = io.choose(existing, this::addressLabel).id();
                shop.users.editAddress(session, id, addressData());
            }
            case 3 -> shop.users.deleteAddress(session, io.choose(existing, this::addressLabel).id());
            default -> invalidChoice();
        }
        io.println("Address book updated.");
    }

    private AddressData addressData() {
        return new AddressData(io.line("Recipient"), io.digits(io.line("Phone number")), io.line("Country"),
                io.line("City"), io.line("Street address"), io.digits(io.line("Postal code")),
                io.line("Label"), io.yes("Set as default address?"));
    }

    private String addressLabel(AddressSnapshot address) {
        AddressData a = address.data();
        return a.label() + " | " + a.recipient() + " | " + a.city() + ", " + a.street()
                + (a.defaultAddress() ? " | Default" : "");
    }

    private void cart() {
        showCart();
        io.println("Cart | 1 Add | 2 Change quantity | 3 Remove product | 4 Clear | 0 Back");
        switch (io.integer("Choice")) {
            case 0 -> { return; }
            case 1 -> shop.carts.add(session, selectProduct().id(), new Quantity(io.integer("Quantity to add")));
            case 2 -> {
                UUID id = selectCartLine().productId();
                shop.carts.changeQuantity(session, id, new Quantity(io.integer("New quantity")));
            }
            case 3 -> shop.carts.remove(session, selectCartLine().productId());
            case 4 -> shop.carts.clear(session);
            default -> invalidChoice();
        }
        showCart();
    }

    private PricedLine selectCartLine() {
        return io.choose(shop.carts.view(session).lines(), l -> l.name() + " | Quantity: " + l.quantity().value());
    }

    private void showCart() {
        CartView cart = shop.carts.view(session);
        if (cart.lines().isEmpty()) { io.println("Your cart is empty."); }
        cart.lines().forEach(l -> io.println(l.name() + " | " + l.quantity().value() + " × " + l.unitPrice()
                + " = " + l.total() + " | Current stock: " + l.availableStock() + (l.active() ? "" : " | Inactive")));
        io.println("Total units: " + cart.units() + " | Total amount: " + cart.total());
    }

    private void checkout() {
        showCart();
        AddressSnapshot address = io.choose(shop.users.addresses(session), this::addressLabel);
        if (io.yes("Place the order with this address and total?")) {
            showOrder(shop.checkout.checkout(session, address.id()));
            io.println("Unpaid order created and cart cleared. Stock has not been deducted yet.");
        }
    }

    private OrderView selectOrder(boolean unpaidOnly) {
        List<OrderView> orders = shop.orders.mine(session).stream()
                .filter(o -> !unpaidOnly || o.status() == OrderStatus.UNPAID).toList();
        return io.choose(orders, this::orderLabel);
    }

    private String orderLabel(OrderView order) {
        return order.id() + " | " + order.total() + " | " + order.status() + " | " + order.createdAt();
    }

    private void showOrder(OrderView order) {
        io.println(orderLabel(order));
        order.lines().forEach(l -> io.println(l.productName() + " | " + l.quantity().value() + " × " + l.unitPrice() + " = " + l.total()));
        ShippingAddressSnapshot a = order.shippingAddress();
        io.println("Shipping: " + a.recipient() + " | " + a.phone() + " | " + a.country() + ", " + a.city()
                + ", " + a.street() + " | " + a.postalCode());
    }

    private void pay() {
        OrderView order = selectOrder(true);
        showOrder(order);
        PaymentSimulator.Outcome outcome = io.choose(Arrays.asList(PaymentSimulator.Outcome.values()), this::outcomeLabel);
        gateway.nextOutcome(outcome);
        showPayment(shop.payments.pay(session, order.id()));
    }

    private String outcomeLabel(PaymentSimulator.Outcome outcome) {
        return switch (outcome) {
            case SUCCESS -> "Simulate success";
            case FAILURE -> "Simulate failure";
            case WRONG_AMOUNT -> "Simulate an incorrect gateway amount";
            case UNVERIFIED -> "Simulate an unverified result";
        };
    }

    private void showPayment(PaymentView payment) {
        io.println("Attempt " + payment.id() + " | Amount: " + payment.amount() + " | Status: " + payment.status());
        if (payment.status() == PaymentStatus.REJECTED) {
            io.println("Payment was rejected. The amount, gateway verification, order status or stock is invalid. Please check your order.");
        }
    }

    private void paymentHistory(boolean confirmAgain) {
        OrderView order = selectOrder(false);
        List<PaymentView> attempts = shop.payments.history(session, order.id());
        if (attempts.isEmpty()) { io.println("No payment attempts have been recorded yet."); return; }
        attempts.forEach(this::showPayment);
        if (confirmAgain) {
            PaymentView selected = io.choose(attempts, p -> p.id() + " | " + p.status());
            showPayment(shop.payments.confirm(session, selected.id()));
        }
    }

    private UUID selectReviewProduct() {
        List<OrderLineSnapshot> purchased = shop.orders.mine(session).stream().filter(o -> o.status() == OrderStatus.PAID)
                .flatMap(o -> o.lines().stream()).collect(java.util.stream.Collectors.toMap(
                        OrderLineSnapshot::productId, l -> l, (first, second) -> first, java.util.LinkedHashMap::new))
                .values().stream().toList();
        return io.choose(purchased, OrderLineSnapshot::productName).productId();
    }

    private void adminOrders() {
        io.println("Filter | 1 All | 2 Unpaid | 3 Paid");
        OrderStatus status = switch (io.integer("Choice")) {
            case 1 -> null;
            case 2 -> OrderStatus.UNPAID;
            case 3 -> OrderStatus.PAID;
            default -> throw new ShopException(ShopException.Code.INVALID_INPUT, "Filter is invalid.");
        };
        List<OrderView> orders = shop.orders.all(session, status);
        if (orders.isEmpty()) { io.println("No orders match this status."); return; }
        OrderView order = io.choose(orders, this::orderLabel);
        showOrder(shop.orders.adminDetail(session, order.id()));
    }

    private ProductView selectProduct() {
        return io.choose(shop.browsing.search(ProductQuery.all()), this::productLabel);
    }

    private ProductView selectAdminProduct() {
        return io.choose(shop.products.inventory(session), this::productLabel);
    }

    private String productLabel(ProductView product) {
        return product.data().name() + " | " + product.data().price() + " | Stock: " + product.stock()
                + (product.active() ? "" : " | Inactive");
    }

    private void showProducts(List<ProductView> products) {
        if (products.isEmpty()) { io.println("No products found."); return; }
        for (ProductView product : products) { io.println(product.id() + " | " + productLabel(product)); }
    }

    private void showDetails(UUID id) {
        ProductDetails details = shop.browsing.details(id);
        ProductView p = details.product();
        io.println(productLabel(p) + " | Category: " + p.categoryName() + " | Brand: " + p.data().brand());
        io.println(p.data().description());
        io.println("Images: " + String.join(", ", p.data().images()));
        io.println("Average rating: " + details.averageRating() + " | Ratings: " + details.ratingCount());
        details.reviews().forEach(r -> io.println(r.authorName() + ": " + r.text()));
    }

    private void search() {
        String text = io.line("Search text; leave blank for all");
        UUID category = io.yes("Filter by category?") ? io.choose(shop.catalog.categories(), CategoryResult::name).id() : null;
        Money min = io.yes("Filter by minimum price?") ? io.money("Minimum") : null;
        Money max = io.yes("Filter by maximum price?") ? io.money("Maximum") : null;
        String brand = io.line("Brand; leave blank for all");
        Score rating = io.yes("Filter by minimum rating?") ? new Score(io.integer("Rating from 1 to 5")) : null;
        boolean available = io.yes("Show only products in stock?");
        ProductQuery.Sort sort = io.choose(Arrays.asList(ProductQuery.Sort.values()), this::sortLabel);
        showProducts(shop.browsing.search(new ProductQuery(text, category, min, max, brand, rating, available, sort)));
    }

    private String sortLabel(ProductQuery.Sort sort) {
        return switch (sort) {
            case CHEAPEST -> "Lowest price";
            case MOST_EXPENSIVE -> "Highest price";
            case NEWEST -> "Newest";
            case MOST_POPULAR -> "Most popular";
            case TOP_RATED -> "Highest rated";
        };
    }

    private ProductData productData() {
        String name = io.line("Product name");
        String description = io.line("Description");
        Money price = io.money("Price");
        String brand = io.line("Brand");
        UUID category = io.choose(shop.catalog.categories(), CategoryResult::name).id();
        String images = io.line("Image URLs separated by commas; leave blank for no images");
        List<String> list = images.isBlank() ? List.of() : Arrays.stream(images.split(",", -1)).map(String::strip).toList();
        return new ProductData(name, description, price, brand, category, list);
    }

    private void invalidChoice() { throw new ShopException(ShopException.Code.INVALID_INPUT, "Invalid option."); }
}
