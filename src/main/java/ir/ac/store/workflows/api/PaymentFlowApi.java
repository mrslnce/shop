package ir.ac.store.workflows.api;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.payment.api.PaymentView;
import java.util.List;
import java.util.UUID;

public interface PaymentFlowApi {
    PaymentView start(Session session, UUID orderId);
    PaymentView confirm(Session session, UUID attemptId);
    PaymentView pay(Session session, UUID orderId);
    List<PaymentView> history(Session session, UUID orderId);
}
