package ir.ac.store;

import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.application.port.out.PaymentGateway;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.ShopException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GatewayContractTest {
    private static final class ControlledGateway implements PaymentGateway {
        private final String transaction = "provider-transaction";
        private UUID order;
        private Money amount;
        private boolean unavailable;
        private boolean wrongOrder;
        private boolean wrongTransaction;
        private boolean nullReceipt;

        @Override public String request(UUID orderId, Money amount) {
            order = orderId; this.amount = amount;
            return transaction;
        }

        @Override public Receipt verify(String id) {
            if (unavailable) { throw new ShopException(ShopException.Code.PAYMENT_REJECTED, "Provider unavailable"); }
            if (nullReceipt) { return null; }
            return new Receipt(wrongTransaction ? "another-transaction" : transaction,
                    wrongOrder ? UUID.randomUUID() : order, amount, true, true);
        }
    }

    @Test void receiptMustBelongToTheSameOrderAndTransaction() {
        ControlledGateway gateway = new ControlledGateway();
        Fixture f = new Fixture(gateway);
        var order = f.order(1);
        var attempt = f.shop.payments.start(f.alice, order.id());
        gateway.wrongOrder = true;
        assertEquals(PaymentStatus.REJECTED, f.shop.payments.confirm(f.alice, attempt.id()).status());
        assertEquals(5, f.stock(f.product.id()));

        ControlledGateway otherGateway = new ControlledGateway();
        Fixture other = new Fixture(otherGateway);
        var otherOrder = other.order(1);
        var otherAttempt = other.shop.payments.start(other.alice, otherOrder.id());
        otherGateway.wrongTransaction = true;
        assertEquals(PaymentStatus.REJECTED, other.shop.payments.confirm(other.alice, otherAttempt.id()).status());
    }

    @Test void duplicateProviderTransactionCannotCreateAnotherAttempt() {
        ControlledGateway gateway = new ControlledGateway();
        Fixture f = new Fixture(gateway);
        var order = f.order(1);
        f.shop.payments.start(f.alice, order.id());
        assertThrows(ShopException.class, () -> f.shop.payments.start(f.alice, order.id()));
        assertEquals(1, f.shop.payments.history(f.alice, order.id()).size());
        assertEquals(OrderStatus.UNPAID, f.shop.orders.detail(f.alice, order.id()).status());
    }

    @Test void verificationOutageKeepsTheAttemptPendingForExplicitRetry() {
        ControlledGateway gateway = new ControlledGateway();
        Fixture f = new Fixture(gateway);
        var order = f.order(1);
        var attempt = f.shop.payments.start(f.alice, order.id());
        gateway.unavailable = true;
        assertThrows(ShopException.class, () -> f.shop.payments.confirm(f.alice, attempt.id()));
        assertEquals(PaymentStatus.PENDING, f.shop.payments.history(f.alice, order.id()).getFirst().status());
        assertEquals(5, f.stock(f.product.id()));
        gateway.unavailable = false;
        assertEquals(PaymentStatus.SUCCEEDED, f.shop.payments.confirm(f.alice, attempt.id()).status());
    }

    @Test void missingReceiptCannotSettleAnOrder() {
        ControlledGateway gateway = new ControlledGateway();
        Fixture f = new Fixture(gateway);
        var order = f.order(1);
        gateway.nullReceipt = true;
        assertEquals(PaymentStatus.REJECTED, f.shop.payments.pay(f.alice, order.id()).status());
        assertEquals(5, f.stock(f.product.id()));
    }
}
