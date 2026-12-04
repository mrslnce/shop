package ir.ac.store.shared.kernel;

import java.math.BigDecimal;

/** Nonnegative amount in the application's single accounting unit. */
public record Money(BigDecimal value) implements Comparable<Money> {
    public static final Money ZERO = new Money(BigDecimal.ZERO);

    public Money {
        Rules.required(value, "Amount");
        Rules.check(value.signum() >= 0, "Amount must not be negative.");
        value = value.stripTrailingZeros();
    }

    public static Money of(String value) {
        try { return new Money(new BigDecimal(Rules.text(value, "Amount"))); }
        catch (NumberFormatException ex) {
            throw new ShopException(ShopException.Code.INVALID_INPUT, "Amount must be a number.");
        }
    }

    public Money add(Money other) { return new Money(value.add(other.value)); }
    public Money multiply(Quantity quantity) {
        return new Money(value.multiply(BigDecimal.valueOf(quantity.value())));
    }
    @Override public int compareTo(Money other) { return value.compareTo(other.value); }
    @Override public String toString() { return value.toPlainString(); }
}
