package ir.ac.store.bootstrap;

import ir.ac.store.modules.accounts.api.AddressData;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.catalog.api.CategoryResult;
import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.shared.kernel.Money;
import java.util.List;

/** Explicit demo fixtures. These credentials are for the in-memory classroom demo. */
public final class DemoData {
    public static final String ADMIN_ID = "admin@example.com";
    public static final String ADMIN_PASSWORD = "Admin123!";
    public static final String CUSTOMER_ID = "customer@example.com";
    public static final String CUSTOMER_PASSWORD = "Customer123!";

    private DemoData() { }

    public static void seed(Shop shop) {
        shop.auth.bootstrapAdmin(ADMIN_ID, ADMIN_PASSWORD);
        Session admin = shop.auth.login(ADMIN_ID, ADMIN_PASSWORD);
        CategoryResult computers = shop.catalog.addCategory(admin, "Computers", true);
        CategoryResult books = shop.catalog.addCategory(admin, "Books", true);
        shop.catalog.addCategory(admin, "Accessories", true);
        shop.products.create(admin, new ProductData("Student laptop", "A laptop for studying and programming",
                Money.of("25000000"), "Sample", computers.id(), List.of("images/laptop.png")), 5);
        shop.products.create(admin, new ProductData("Software design book", "Exercises in modeling and object-oriented design",
                Money.of("450000"), "University", books.id(), List.of("images/book.png")), 10);
        shop.auth.logout(admin);
        shop.auth.register(CUSTOMER_ID, CUSTOMER_PASSWORD);
        Session customer = shop.auth.login(CUSTOMER_ID, CUSTOMER_PASSWORD);
        shop.users.editProfile(customer, "Demo customer", CUSTOMER_ID);
        shop.users.addAddress(customer, new AddressData("Demo customer", "09123456789", "Iran", "Tehran",
                "1 University Street", "1234567890", "Home", true));
        shop.auth.logout(customer);
    }
}
