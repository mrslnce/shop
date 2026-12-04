package ir.ac.store.modules.payment.application.usecase;

import ir.ac.store.modules.accounts.api.Role;
import ir.ac.store.modules.accounts.api.Session;
import ir.ac.store.modules.payment.api.PaymentApi;
import ir.ac.store.modules.payment.api.PaymentStatus;
import ir.ac.store.modules.payment.api.PaymentVerification;
import ir.ac.store.modules.payment.api.PaymentView;
import ir.ac.store.modules.payment.application.port.out.AccessControlPort;
import ir.ac.store.modules.payment.application.port.out.PaymentGateway;
import ir.ac.store.modules.payment.domain.entity.PaymentAttempt;
import ir.ac.store.modules.payment.domain.repository.PaymentAttemptRepository;
import ir.ac.store.shared.kernel.Money;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.shared.kernel.ShopException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public final class PaymentService implements PaymentApi {
    private final PaymentAttemptRepository attempts;
    private final AccessControlPort access;
    private final PaymentGateway gateway;
    private final Clock clock;
    public PaymentService(PaymentAttemptRepository attempts, AccessControlPort access, PaymentGateway gateway, Clock clock) {
        this.attempts = attempts; this.access = access; this.gateway = gateway; this.clock = clock;
    }
    @Override public PaymentView start(Session session, UUID orderId, Money amount) {
        UUID customer = access.authenticate(session, Role.CUSTOMER).id();
        Rules.required(orderId, "Order"); Rules.required(amount, "Amount");
        String transaction = Rules.text(gateway.request(orderId, amount), "Transaction ID");
        if (attempts.findAll().stream().anyMatch(a -> a.transactionId().equals(transaction))) {
            throw new ShopException(ShopException.Code.PAYMENT_REJECTED, "Gateway transaction ID has already been used.");
        }
        PaymentAttempt attempt = new PaymentAttempt(UUID.randomUUID(), orderId, customer, transaction, amount, clock.instant());
        attempts.save(attempt); return view(attempt);
    }
    @Override public PaymentView detail(Session session, UUID id) { return view(ownedAttempt(session, id)); }
    @Override public PaymentVerification verify(Session session, UUID id) {
        PaymentAttempt attempt = ownedAttempt(session, id);
        Rules.check(attempt.status() == PaymentAttempt.Status.PENDING, "Payment attempt is already finalized.");
        PaymentGateway.Receipt receipt = gateway.verify(attempt.transactionId());
        if (receipt == null || !receipt.authentic() || !attempt.transactionId().equals(receipt.transactionId())
                || !attempt.orderId().equals(receipt.orderId()) || !attempt.amount().equals(receipt.amount())) {
            return PaymentVerification.REJECTED;
        }
        return receipt.successful() ? PaymentVerification.VALID_SUCCESS : PaymentVerification.FAILED;
    }
    @Override public PaymentView finish(Session session, UUID id, PaymentStatus status) {
        PaymentAttempt attempt = ownedAttempt(session, id);
        attempt.finish(PaymentAttempt.Status.valueOf(Rules.required(status, "Status").name()));
        attempts.save(attempt); return view(attempt);
    }
    @Override public List<PaymentView> history(Session session, UUID orderId) {
        UUID owner = access.authenticate(session, Role.CUSTOMER).id();
        return attempts.findAll().stream().filter(a -> a.customerId().equals(owner) && a.orderId().equals(orderId)).map(this::view).toList();
    }
    private PaymentAttempt ownedAttempt(Session session, UUID id) {
        UUID customer = access.authenticate(session, Role.CUSTOMER).id();
        PaymentAttempt attempt = attempts.findById(id).orElseThrow(() -> new ShopException(ShopException.Code.NOT_FOUND, "Payment attempt was not found."));
        Rules.owns(attempt.customerId(), customer); return attempt;
    }
    private PaymentView view(PaymentAttempt attempt) {
        return new PaymentView(attempt.id(), attempt.orderId(), attempt.amount(), PaymentStatus.valueOf(attempt.status().name()), attempt.createdAt());
    }
}
