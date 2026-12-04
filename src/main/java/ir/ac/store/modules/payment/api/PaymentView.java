package ir.ac.store.modules.payment.api;

import ir.ac.store.shared.kernel.Money;
import java.time.Instant;
import java.util.UUID;

public record PaymentView(UUID id, UUID orderId, Money amount, PaymentStatus status, Instant createdAt) { }
