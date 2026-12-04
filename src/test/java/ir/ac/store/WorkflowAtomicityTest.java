package ir.ac.store;

import ir.ac.store.modules.cart.api.CartSnapshot;
import ir.ac.store.modules.cart.application.usecase.CartService;
import ir.ac.store.modules.cart.infrastructure.integration.CatalogProductAdapter;
import ir.ac.store.modules.cart.infrastructure.integration.InventoryStockAdapter;
import ir.ac.store.modules.cart.infrastructure.persistence.memory.InMemoryCartRepository;
import ir.ac.store.modules.inventory.application.usecase.InventoryService;
import ir.ac.store.modules.inventory.infrastructure.persistence.memory.InMemoryStockMovementRepository;
import ir.ac.store.modules.inventory.infrastructure.persistence.memory.InMemoryStockRepository;
import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.ordering.application.usecase.OrderService;
import ir.ac.store.modules.ordering.infrastructure.persistence.memory.InMemoryOrderRepository;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.api.PaymentVerification;
import ir.ac.store.modules.payment.api.PaymentView;
import ir.ac.store.modules.payment.application.usecase.PaymentService;
import ir.ac.store.modules.payment.infrastructure.persistence.memory.InMemoryPaymentAttemptRepository;
import ir.ac.store.shared.kernel.Quantity;
import ir.ac.store.workflows.application.port.out.CartPort;
import ir.ac.store.workflows.application.port.out.PaymentPort;
import ir.ac.store.workflows.application.usecase.CheckoutUseCase;
import ir.ac.store.workflows.application.usecase.OrderPaymentService;
import ir.ac.store.workflows.infrastructure.integration.AccountsAdapter;
import ir.ac.store.workflows.infrastructure.integration.CartAdapter;
import ir.ac.store.workflows.infrastructure.integration.CatalogAdapter;
import ir.ac.store.workflows.infrastructure.integration.InventoryAdapter;
import ir.ac.store.workflows.infrastructure.integration.OrderingAdapter;
import ir.ac.store.workflows.infrastructure.transaction.InMemoryUnitOfWork;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkflowAtomicityTest {
    @Test void checkoutRollsBackCreatedOrderAndClearedCartWhenClearFailsAfterWriting() {
        Harness h = new Harness();
        h.carts.add(h.f.alice, h.f.product.id(), new Quantity(2));
        CartPort failingCart = new CartPort() {
            @Override public CartSnapshot snapshot(ir.ac.store.modules.accounts.api.Session session) {
                return h.carts.snapshot(session);
            }
            @Override public void clear(ir.ac.store.modules.accounts.api.Session session) {
                h.carts.clear(session);
                throw new IllegalStateException("failure after clearing cart");
            }
        };
        var checkout = new CheckoutUseCase(new AccountsAdapter(h.f.shop.users), failingCart,
                new CatalogAdapter(h.f.shop.catalog), new InventoryAdapter(h.inventory), new OrderingAdapter(h.orders), h.unit);
        assertThrows(IllegalStateException.class, () -> checkout.checkout(h.f.alice, h.f.address.id()));
        assertTrue(h.orders.mine(h.f.alice).isEmpty());
        assertEquals(2, h.carts.view(h.f.alice).units());
        assertEquals(5, h.inventory.stock(h.f.product.id()).quantity());
    }

    @Test void paymentRollsBackStockMovementOrderAndAttemptWhenFinalSaveFailsThenAllowsRetry() {
        Harness h = new Harness();
        h.carts.add(h.f.alice, h.f.product.id(), new Quantity(2));
        var checkout = new CheckoutUseCase(new AccountsAdapter(h.f.shop.users), new CartAdapter(h.carts),
                new CatalogAdapter(h.f.shop.catalog), new InventoryAdapter(h.inventory), new OrderingAdapter(h.orders), h.unit);
        OrderView order = checkout.checkout(h.f.alice, h.f.address.id());
        boolean[] fail = {true};
        PaymentPort failingPayment = new PaymentPort() {
            @Override public PaymentView start(ir.ac.store.modules.accounts.api.Session session, UUID id, ir.ac.store.shared.kernel.Money amount) {
                return h.payment.start(session, id, amount);
            }
            @Override public PaymentView detail(ir.ac.store.modules.accounts.api.Session session, UUID id) { return h.payment.detail(session, id); }
            @Override public PaymentVerification verify(ir.ac.store.modules.accounts.api.Session session, UUID id) { return h.payment.verify(session, id); }
            @Override public PaymentView finish(ir.ac.store.modules.accounts.api.Session session, UUID id, PaymentStatus status) {
                PaymentView result = h.payment.finish(session, id, status);
                if (fail[0]) { throw new IllegalStateException("failure after final payment save"); }
                return result;
            }
            @Override public List<PaymentView> history(ir.ac.store.modules.accounts.api.Session session, UUID id) { return h.payment.history(session, id); }
        };
        var flow = new OrderPaymentService(new OrderingAdapter(h.orders), new CatalogAdapter(h.f.shop.catalog),
                new InventoryAdapter(h.inventory), failingPayment, h.unit);
        PaymentView attempt = flow.start(h.f.alice, order.id());
        assertThrows(IllegalStateException.class, () -> flow.confirm(h.f.alice, attempt.id()));
        assertEquals(5, h.inventory.stock(h.f.product.id()).quantity());
        assertTrue(h.inventory.history(h.f.admin).isEmpty());
        assertEquals(OrderStatus.UNPAID, h.orders.detail(h.f.alice, order.id()).status());
        assertEquals(PaymentStatus.PENDING, h.payment.detail(h.f.alice, attempt.id()).status());
        fail[0] = false;
        assertEquals(PaymentStatus.SUCCEEDED, flow.confirm(h.f.alice, attempt.id()).status());
        assertEquals(3, h.inventory.stock(h.f.product.id()).quantity());
        assertEquals(1, h.inventory.history(h.f.admin).size());
        assertEquals(OrderStatus.PAID, h.orders.detail(h.f.alice, order.id()).status());
    }

    private static final class Harness {
        final Fixture f = new Fixture();
        final InMemoryStockRepository stockRepo = new InMemoryStockRepository();
        final InMemoryStockMovementRepository movementRepo = new InMemoryStockMovementRepository();
        final InMemoryCartRepository cartRepo = new InMemoryCartRepository();
        final InMemoryOrderRepository orderRepo = new InMemoryOrderRepository();
        final InMemoryPaymentAttemptRepository attemptRepo = new InMemoryPaymentAttemptRepository();
        final InMemoryUnitOfWork unit = new InMemoryUnitOfWork(List.of(stockRepo, movementRepo, cartRepo, orderRepo, attemptRepo));
        final InventoryService inventory = new InventoryService(stockRepo, movementRepo,
                new ir.ac.store.modules.inventory.infrastructure.integration.AccountsAccessAdapter(f.shop.auth), f.clock);
        final CartService carts = new CartService(cartRepo,
                new ir.ac.store.modules.cart.infrastructure.integration.AccountsAccessAdapter(f.shop.auth),
                new CatalogProductAdapter(f.shop.catalog), new InventoryStockAdapter(inventory));
        final OrderService orders = new OrderService(orderRepo,
                new ir.ac.store.modules.ordering.infrastructure.integration.AccountsAccessAdapter(f.shop.auth), f.clock);
        final PaymentService payment = new PaymentService(attemptRepo,
                new ir.ac.store.modules.payment.infrastructure.integration.AccountsAccessAdapter(f.shop.auth), f.gateway, f.clock);
        Harness() { inventory.initialize(f.admin, f.product.id(), 5); }
    }
}
