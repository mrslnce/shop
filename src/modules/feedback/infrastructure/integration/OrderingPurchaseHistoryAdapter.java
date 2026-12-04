package modules.feedback.infrastructure.integration;

import modules.feedback.application.port.out.PurchaseHistoryPort;
import modules.ordering.api.OrderingApi;
import java.util.UUID;

public final class OrderingPurchaseHistoryAdapter implements PurchaseHistoryPort {
    private final OrderingApi ordering;
    public OrderingPurchaseHistoryAdapter(OrderingApi ordering) { this.ordering = ordering; }
    @Override public boolean purchased(UUID customerId, UUID productId) { return ordering.purchased(customerId, productId); }
}
