package workflows.infrastructure.integration;

import modules.accounts.api.Session;
import modules.payment.api.PaymentApi;
import modules.payment.api.PaymentStatus;
import modules.payment.api.PaymentVerification;
import modules.payment.api.PaymentView;
import shared.kernel.Money;
import workflows.application.port.out.PaymentPort;
import java.util.List;
import java.util.UUID;

public final class PaymentAdapter implements PaymentPort {
    private final PaymentApi provider;
    public PaymentAdapter(PaymentApi provider) { this.provider = provider; }
    @Override public PaymentView start(Session session, UUID orderId, Money amount) { return provider.start(session, orderId, amount); }
    @Override public PaymentView detail(Session session, UUID id) { return provider.detail(session, id); }
    @Override public PaymentVerification verify(Session session, UUID id) { return provider.verify(session, id); }
    @Override public PaymentView finish(Session session, UUID id, PaymentStatus status) { return provider.finish(session, id, status); }
    @Override public List<PaymentView> history(Session session, UUID orderId) { return provider.history(session, orderId); }
}
