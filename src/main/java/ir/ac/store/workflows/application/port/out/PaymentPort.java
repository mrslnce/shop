package ir.ac.store.workflows.application.port.out;

import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.api.PaymentVerification;
import ir.ac.store.modules.payment.api.PaymentView;
import ir.ac.store.shared.kernel.Money;
import java.util.List;
import java.util.UUID;

public interface PaymentPort {
    PaymentView start(Session session, UUID orderId, Money amount);
    PaymentView detail(Session session, UUID id);
    PaymentVerification verify(Session session, UUID id);
    PaymentView finish(Session session, UUID id, PaymentStatus status);
    List<PaymentView> history(Session session, UUID orderId);
}
