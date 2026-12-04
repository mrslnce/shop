package modules.cart.api;

import shared.kernel.Money;
import java.util.List;

public record CartView(List<PricedLine> lines, Money total, long units) {
    public CartView { lines = List.copyOf(lines); }
}
