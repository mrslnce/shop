package ir.ac.store.modules.payment.application.port.out;

import ir.ac.store.shared.kernel.Money;
import java.util.UUID;

/** Only verified server-side receipts can settle orders. No client-supplied amount. */
public interface PaymentGateway {
    record Receipt(String transactionId, UUID orderId, Money amount, boolean successful, boolean authentic) { }

    String request(UUID orderId, Money amount);
    Receipt verify(String transactionId);
}
