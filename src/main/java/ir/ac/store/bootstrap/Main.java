package ir.ac.store.bootstrap;

import ir.ac.store.modules.payment.infrastructure.gateway.FakePaymentGateway;
import ir.ac.store.presentation.cli.ConsoleInput;
import ir.ac.store.presentation.cli.ShopCli;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        ConsoleInput io = new ConsoleInput(new InputStreamReader(System.in, StandardCharsets.UTF_8),
                new OutputStreamWriter(System.out, StandardCharsets.UTF_8), System.console());
        FakePaymentGateway gateway = new FakePaymentGateway();
        Shop shop = new Shop(Clock.systemUTC(), gateway,
                (identity, code) -> io.println("[Demo recovery channel] " + identity + " | Code: " + code), 1000);
        DemoData.seed(shop);
        io.println("Educational store | All data is cleared when the application exits.");
        io.println("Administrator account: " + DemoData.ADMIN_ID + " / " + DemoData.ADMIN_PASSWORD);
        io.println("Demo customer account: " + DemoData.CUSTOMER_ID + " / " + DemoData.CUSTOMER_PASSWORD);
        io.println("All amounts use a single currency unit. Payments and password recovery are simulated.");
        new ShopCli(shop, gateway, io).run();
    }
}
