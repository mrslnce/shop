package ir.ac.store.shared.kernel;


/** A strictly positive count of units; stock itself may be zero. */
public record Quantity(int value) {
    public Quantity { Rules.check(value > 0, "Quantity must be at least one."); }
}
