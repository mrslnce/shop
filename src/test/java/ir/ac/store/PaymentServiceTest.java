package ir.ac.store;

import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.infrastructure.gateway.FakePaymentGateway;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.shared.kernel.ShopException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {
    private Fixture f;
    @BeforeEach void setup() { f = new Fixture(); }

    @Test @DisplayName("US-23 US-25 DS-17: success commits payment, order and stock once")
    void successSettlesOrder() {
        var order = f.order(2);
        var payment = f.shop.payments.pay(f.alice, order.id());
        assertEquals(PaymentStatus.SUCCEEDED, payment.status());
        assertEquals(order.total(), payment.amount());
        assertEquals(OrderStatus.PAID, f.shop.orders.detail(f.alice, order.id()).status());
        assertEquals(3, f.stock(f.product.id()));
        assertEquals(1, f.shop.inventory.history(f.admin).size());
    }

    @Test @DisplayName("US-24 DS-32 DS-33: failure preserves stock and permits a new attempt")
    void failedPaymentAndRetry() {
        var order = f.order(1);
        f.gateway.nextOutcome(FakePaymentGateway.Outcome.FAILURE);
        var failed = f.shop.payments.pay(f.alice, order.id());
        assertEquals(PaymentStatus.FAILED, failed.status());
        assertEquals(OrderStatus.UNPAID, f.shop.orders.detail(f.alice, order.id()).status());
        assertEquals(5, f.stock(f.product.id()));
        var success = f.shop.payments.pay(f.alice, order.id());
        assertNotEquals(failed.id(), success.id());
        assertEquals(PaymentStatus.SUCCEEDED, success.status());
        assertEquals(PaymentStatus.FAILED, f.shop.payments.history(f.alice, order.id()).getFirst().status());
        assertEquals(2, f.shop.payments.history(f.alice, order.id()).size());
    }

    @Test @DisplayName("US-25 DS-34: mismatched gateway amount is rejected")
    void wrongAmountIsRejected() {
        var order = f.order(1);
        f.gateway.nextOutcome(FakePaymentGateway.Outcome.WRONG_AMOUNT);
        assertEquals(PaymentStatus.REJECTED, f.shop.payments.pay(f.alice, order.id()).status());
        assertEquals(OrderStatus.UNPAID, f.shop.orders.detail(f.alice, order.id()).status());
        assertEquals(5, f.stock(f.product.id()));
        assertTrue(f.shop.inventory.history(f.admin).isEmpty());
    }

    @Test @DisplayName("US-25: unverified gateway success is rejected")
    void unverifiedSuccessIsRejected() {
        var order = f.order(1);
        f.gateway.nextOutcome(FakePaymentGateway.Outcome.UNVERIFIED);
        assertEquals(PaymentStatus.REJECTED, f.shop.payments.pay(f.alice, order.id()).status());
        assertEquals(5, f.stock(f.product.id()));
    }

    @Test @DisplayName("US-23 US-25 DS-35: duplicate confirmation is idempotent")
    void duplicateConfirmationAndFreshPayment() {
        var order = f.order(1);
        var payment = f.shop.payments.pay(f.alice, order.id());
        assertEquals(payment, f.shop.payments.confirm(f.alice, payment.id()));
        assertEquals(4, f.stock(f.product.id()));
        assertEquals(1, f.shop.payments.history(f.alice, order.id()).size());
        assertEquals(1, f.shop.inventory.history(f.admin).size());
        assertThrows(ShopException.class, () -> f.shop.payments.start(f.alice, order.id()));
    }

    @Test void anotherCustomersOrderAndPaymentCannotBeAccessed() {
        var order = f.order(1);
        assertThrows(ShopException.class, () -> f.shop.payments.start(f.bob, order.id()));
        var attempt = f.shop.payments.start(f.alice, order.id());
        assertThrows(ShopException.class, () -> f.shop.payments.confirm(f.bob, attempt.id()));
        assertThrows(ShopException.class, () -> f.shop.payments.history(f.bob, order.id()));
        assertEquals(PaymentStatus.PENDING, f.shop.payments.history(f.alice, order.id()).getFirst().status());
    }

    @Test void stockIsCheckedAgainBeforeStartingPayment() {
        var order = f.order(5);
        f.shop.inventory.adjust(f.admin, f.product.id(), -1);
        assertThrows(ShopException.class, () -> f.shop.payments.start(f.alice, order.id()));
        assertTrue(f.shop.payments.history(f.alice, order.id()).isEmpty());
        assertEquals(4, f.stock(f.product.id()));
    }

    @Test void lateStockShortageDoesNotPartiallyCommitMultiLineOrder() {
        f.shop.carts.add(f.alice, f.product.id(), new Quantity(1));
        f.shop.carts.add(f.alice, f.second.id(), new Quantity(8));
        var order = f.shop.checkout.checkout(f.alice, f.address.id());
        var attempt = f.shop.payments.start(f.alice, order.id());
        f.shop.inventory.adjust(f.admin, f.second.id(), -1);
        assertEquals(PaymentStatus.REJECTED, f.shop.payments.confirm(f.alice, attempt.id()).status());
        assertEquals(5, f.stock(f.product.id()));
        assertEquals(7, f.stock(f.second.id()));
        assertEquals(OrderStatus.UNPAID, f.shop.orders.detail(f.alice, order.id()).status());
        assertEquals(1, f.shop.inventory.history(f.admin).size());
    }

    @Test void multiplePendingAttemptsCannotSettleTheSameOrderTwice() {
        var order = f.order(1);
        var first = f.shop.payments.start(f.alice, order.id());
        var second = f.shop.payments.start(f.alice, order.id());
        assertEquals(PaymentStatus.SUCCEEDED, f.shop.payments.confirm(f.alice, first.id()).status());
        assertEquals(PaymentStatus.REJECTED, f.shop.payments.confirm(f.alice, second.id()).status());
        assertEquals(4, f.stock(f.product.id()));
        assertEquals(1, f.shop.inventory.history(f.admin).size());
    }
}
