package workflows.application.port.out;

import modules.accounts.api.Session;
import modules.payment.api.PaymentStatus;
import modules.payment.api.PaymentVerification;
import modules.payment.api.PaymentView;
import shared.kernel.Money;
import java.util.List;
import java.util.UUID;

public interface PaymentPort {
    PaymentView start(Session session, UUID orderId, Money amount);
    PaymentView detail(Session session, UUID id);
    PaymentVerification verify(Session session, UUID id);
    PaymentView finish(Session session, UUID id, PaymentStatus status);
    List<PaymentView> history(Session session, UUID orderId);
}
