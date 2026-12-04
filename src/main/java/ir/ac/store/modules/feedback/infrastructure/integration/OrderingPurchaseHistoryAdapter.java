package ir.ac.store.modules.feedback.infrastructure.integration;

import ir.ac.store.modules.feedback.application.port.out.PurchaseHistoryPort;
import ir.ac.store.modules.ordering.api.OrderingApi;
import java.util.UUID;

public final class OrderingPurchaseHistoryAdapter implements PurchaseHistoryPort {
    private final OrderingApi ordering;
    public OrderingPurchaseHistoryAdapter(OrderingApi ordering) { this.ordering = ordering; }
    @Override public boolean purchased(UUID customerId, UUID productId) { return ordering.purchased(customerId, productId); }
}
