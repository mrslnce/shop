package ir.ac.store.modules.feedback.application.port.out;

import java.util.UUID;

public interface PurchaseHistoryPort { boolean purchased(UUID customerId, UUID productId); }
