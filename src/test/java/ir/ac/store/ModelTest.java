package ir.ac.store;

import ir.ac.store.modules.catalog.api.ProductData;
import ir.ac.store.modules.feedback.api.Score;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.ShopException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModelTest {
    @Test void amountsAreExactAndScaleIndependent() {
        assertEquals(Money.of("100.50"), Money.of("100.500"));
        assertEquals(Money.of("0.3"), Money.of("0.1").add(Money.of("0.2")));
        assertEquals(Money.of("301.5"), Money.of("100.50").multiply(new Quantity(3)));
    }

    @Test void invalidValuesAreRejectedWithAssertionsDisabledToo() {
        assertThrows(ShopException.class, () -> new Money(new BigDecimal("-1")));
        assertThrows(ShopException.class, () -> Money.of("not-a-number"));
        assertThrows(ShopException.class, () -> new Quantity(0));
        assertThrows(ShopException.class, () -> new Quantity(-1));
        assertThrows(ShopException.class, () -> new Score(0));
        assertThrows(ShopException.class, () -> new Score(6));
        assertDoesNotThrow(() -> new Score(1));
        assertDoesNotThrow(() -> new Score(5));
    }

    @Test void inputAndOutputListsCannotChangeProductMetadata() {
        Fixture f = new Fixture();
        List<String> images = new ArrayList<>(List.of("one.png"));
        ProductData data = new ProductData("Name", "", Money.ZERO, "", f.category.id(), images);
        images.clear();
        assertEquals(List.of("one.png"), data.images());
        assertThrows(UnsupportedOperationException.class, () -> data.images().clear());
    }

    @Test void cartSnapshotsAreIsolated() {
        Fixture f = new Fixture();
        var original = f.shop.carts.add(f.alice, f.product.id(), new Quantity(1));
        f.shop.carts.add(f.alice, f.product.id(), new Quantity(1));
        assertEquals(1, original.lines().getFirst().quantity().value());
        assertThrows(UnsupportedOperationException.class, () -> original.lines().clear());
    }
}
