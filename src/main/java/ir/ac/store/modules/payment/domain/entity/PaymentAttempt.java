package ir.ac.store.modules.payment.domain.entity;

import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import java.time.Instant;
import java.util.UUID;

public final class PaymentAttempt {
    public enum Status { PENDING, FAILED, REJECTED, SUCCEEDED }

    private final UUID id;
    private final UUID orderId;
    private final UUID customerId;
    private final String transactionId;
    private final Money amount;
    private final Instant createdAt;
    private Status status = Status.PENDING;

    public PaymentAttempt(UUID id, UUID orderId, UUID customerId, String transactionId, Money amount, Instant createdAt) {
        this.id = Rules.required(id, "Attempt ID");
        this.customerId = Rules.required(customerId, "Customer");
        this.orderId = Rules.required(orderId, "Order");
        this.transactionId = Rules.text(transactionId, "Transaction ID");
        this.amount = Rules.required(amount, "Amount");
        this.createdAt = Rules.required(createdAt, "Time");
    }

    public UUID id() { return id; }
    public UUID customerId() { return customerId; }
    public UUID orderId() { return orderId; }
    public String transactionId() { return transactionId; }
    public Money amount() { return amount; }
    public Instant createdAt() { return createdAt; }
    public Status status() { return status; }

    public PaymentAttempt copy() {
        PaymentAttempt copy = new PaymentAttempt(id, orderId, customerId, transactionId, amount, createdAt);
        copy.status = status;
        return copy;
    }

    public void finish(Status status) {
        Rules.check(this.status == Status.PENDING && status != null && status != Status.PENDING,
                "A finalized payment attempt cannot be changed.");
        this.status = status;
    }
}
