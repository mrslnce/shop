package ir.ac.store;

import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.presentation.cli.ConsoleInput;
import ir.ac.store.presentation.cli.ShopCli;
import ir.ac.store.shared.kernel.Money;
import java.io.StringReader;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CliTest {
    @Test void customerCanBuyReviewAndRateThroughTheCli() {
        Fixture f = new Fixture();
        String input = String.join("\n", "2", "alice@example.com", "alice-pass", "7", "1", "1", "1",
                "8", "1", "y", "10", "1", "1", "12", "1", "Useful", "13", "1", "5", "9", "1", "0", "0") + "\n";
        String output = run(f, input);
        assertFalse(output.contains("Error ["), output);
        assertTrue(output.contains("SUCCEEDED"), output);
        assertTrue(output.contains("Review submitted"), output);
        assertTrue(output.contains("Rating submitted"), output);
        assertEquals(OrderStatus.PAID, f.shop.orders.mine(f.alice).getFirst().status());
    }

    @Test void invalidInputsAndEofDoNotCrashTheCli() {
        Fixture f = new Fixture();
        String output = run(f, "nonsense\n99\n");
        assertTrue(output.contains("INVALID_INPUT"));
        assertTrue(output.contains("Goodbye"));
    }

    @Test void emptySearchIsExplained() {
        Fixture f = new Fixture();
        String input = "4\nabsent\nn\nn\nn\n\nn\nn\n1\n0\n";
        assertTrue(run(f, input).contains("No products found"));
    }

    @Test void administratorCanInspectAndAdjustInventory() {
        Fixture f = new Fixture();
        String output = run(f, "2\nadmin@example.com\nadmin-pass\n1\n5\n1\n2\n6\n7\n1\n0\n0\n");
        assertFalse(output.contains("Error ["), output);
        assertTrue(output.contains("Stock and history updated"));
        assertEquals(1, f.shop.inventory.history(f.admin).size());
    }

    @Test void unicodeDigitsAreAccepted() {
        ConsoleInput io = new ConsoleInput(new StringReader("۱۲\n۱۰۰.۵\n"), new StringWriter());
        assertEquals(12, io.integer("n"));
        assertEquals(Money.of("100.5"), io.money("money"));
    }

    @Test void englishYesAndNoAnswersAreAccepted() {
        ConsoleInput io = new ConsoleInput(new StringReader("yes\nNO\ny\nn\n"), new StringWriter());
        assertTrue(io.yes("Continue?"));
        assertFalse(io.yes("Continue?"));
        assertTrue(io.yes("Continue?"));
        assertFalse(io.yes("Continue?"));
    }

    private String run(Fixture f, String input) {
        StringWriter output = new StringWriter();
        new ShopCli(f.shop, f.gateway, new ConsoleInput(new StringReader(input), output)).run();
        return output.toString();
    }
}
