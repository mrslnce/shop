package ir.ac.store.workflows.application.usecase;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.inventory.api.StockRequest;
import ir.ac.store.modules.ordering.api.OrderStatus;
import ir.ac.store.modules.ordering.api.OrderView;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.api.PaymentVerification;
import ir.ac.store.modules.payment.api.PaymentView;
import ir.ac.store.shared.kernel.ShopException;
import ir.ac.store.workflows.api.PaymentFlowApi;
import ir.ac.store.workflows.application.port.out.CatalogPort;
import ir.ac.store.workflows.application.port.out.InventoryPort;
import ir.ac.store.workflows.application.port.out.OrderingPort;
import ir.ac.store.workflows.application.port.out.PaymentPort;
import ir.ac.store.workflows.application.port.out.UnitOfWork;
import java.util.List;
import java.util.UUID;

public final class OrderPaymentService implements PaymentFlowApi {
    private final OrderingPort orders;
    private final CatalogPort catalog;
    private final InventoryPort inventory;
    private final PaymentPort payments;
    private final UnitOfWork unitOfWork;
    public OrderPaymentService(OrderingPort orders, CatalogPort catalog, InventoryPort inventory,
                               PaymentPort payments, UnitOfWork unitOfWork) {
        this.orders = orders; this.catalog = catalog; this.inventory = inventory; this.payments = payments; this.unitOfWork = unitOfWork;
    }
    @Override public PaymentView start(Session session, UUID orderId) {
        OrderView order = orders.detail(session, orderId);
        requirePayable(order);
        return payments.start(session, orderId, order.total());
    }
    @Override public PaymentView confirm(Session session, UUID attemptId) {
        PaymentView attempt = payments.detail(session, attemptId);
        OrderView order = orders.detail(session, attempt.orderId());
        if (attempt.status() != PaymentStatus.PENDING) { return attempt; }
        // Provider I/O is outside the local commit; exceptions leave the attempt pending.
        PaymentVerification receipt = payments.verify(session, attemptId);
        if (receipt == PaymentVerification.REJECTED) { return payments.finish(session, attemptId, PaymentStatus.REJECTED); }
        if (receipt == PaymentVerification.FAILED) { return payments.finish(session, attemptId, PaymentStatus.FAILED); }
        try {
            return unitOfWork.execute(() -> {
                OrderView current = orders.detail(session, order.id());
                requirePayable(current);
                inventory.deduct(session, current.id(), stockRequests(current));
                orders.markPaid(session, current.id());
                return payments.finish(session, attemptId, PaymentStatus.SUCCEEDED);
            });
        } catch (ShopException ex) {
            if (ex.code() != ShopException.Code.OUT_OF_STOCK && ex.code() != ShopException.Code.NOT_PAYABLE) { throw ex; }
            return payments.finish(session, attemptId, PaymentStatus.REJECTED);
        }
    }
    @Override public PaymentView pay(Session session, UUID orderId) { return confirm(session, start(session, orderId).id()); }
    @Override public List<PaymentView> history(Session session, UUID orderId) {
        orders.detail(session, orderId); return payments.history(session, orderId);
    }
    private void requirePayable(OrderView order) {
        if (order.status() != OrderStatus.UNPAID) { throw new ShopException(ShopException.Code.NOT_PAYABLE, "An order that is already paid cannot be paid again."); }
        for (var line : order.lines()) {
            if (!catalog.detail(line.productId()).active()) { throw new ShopException(ShopException.Code.NOT_PAYABLE, "Inactive products cannot be purchased."); }
        }
        inventory.requireAvailable(stockRequests(order));
    }
    private List<StockRequest> stockRequests(OrderView order) {
        return order.lines().stream().map(l -> new StockRequest(l.productId(), l.quantity())).toList();
    }
}
