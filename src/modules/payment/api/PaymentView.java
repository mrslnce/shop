package modules.payment.api;

import shared.kernel.Money;
import java.time.Instant;
import java.util.UUID;

public record PaymentView(UUID id, UUID orderId, Money amount, PaymentStatus status, Instant createdAt) { }
