package ir.ac.store.modules.payment.infrastructure.gateway;

import ir.ac.store.modules.payment.api.PaymentSimulator;
import ir.ac.store.modules.payment.application.port.out.PaymentGateway;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Local simulator: selecting an outcome does not change an order's trusted amount. */
public final class FakePaymentGateway implements PaymentGateway, PaymentSimulator {
    private final Map<String, Receipt> receipts = new HashMap<>();
    private Outcome nextOutcome = Outcome.SUCCESS;

    public void nextOutcome(Outcome outcome) { nextOutcome = Rules.required(outcome, "Simulator outcome"); }

    @Override public String request(UUID orderId, Money amount) {
        String transaction = UUID.randomUUID().toString();
        Outcome selected = nextOutcome;
        nextOutcome = Outcome.SUCCESS;
        Money verifiedAmount = selected == Outcome.WRONG_AMOUNT ? amount.add(Money.of("1")) : amount;
        receipts.put(transaction, new Receipt(transaction, orderId, verifiedAmount,
                selected != Outcome.FAILURE, selected != Outcome.UNVERIFIED));
        return transaction;
    }

    @Override public Receipt verify(String transactionId) {
        Receipt receipt = receipts.get(transactionId);
        if (receipt == null) { throw new ShopException(ShopException.Code.PAYMENT_REJECTED, "Transaction was not found at the payment gateway."); }
        return receipt;
    }
}
