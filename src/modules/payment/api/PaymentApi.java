package modules.payment.api;

import modules.accounts.api.Session;
import shared.kernel.Money;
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
