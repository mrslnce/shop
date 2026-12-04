package ir.ac.store.modules.payment.api;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.shared.kernel.Money;
import java.util.List;
import java.util.UUID;

/** Internal module API; the payment workflow supplies trusted order snapshots. */
public interface PaymentApi {
    PaymentView start(Session session, UUID orderId, Money amount);
    PaymentView detail(Session session, UUID attemptId);
    PaymentVerification verify(Session session, UUID attemptId);
    PaymentView finish(Session session, UUID attemptId, PaymentStatus status);
    List<PaymentView> history(Session session, UUID orderId);
}
