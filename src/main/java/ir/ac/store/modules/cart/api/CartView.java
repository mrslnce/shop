package ir.ac.store.modules.cart.api;

import ir.ac.store.shared.kernel.Money;
import java.util.List;

public record CartView(List<PricedLine> lines, Money total, long units) {
    public CartView { lines = List.copyOf(lines); }
}
