package ir.ac.store.bootstrap;

import ir.ac.store.modules.accounts.api.AccountsApi;
import ir.ac.store.modules.accounts.api.AuthenticationApi;
import ir.ac.store.modules.accounts.application.port.out.RecoveryChannel;
import ir.ac.store.modules.accounts.application.usecase.AccountsService;
import ir.ac.store.modules.accounts.infrastructure.persistence.memory.InMemoryRecoveryRepository;
import ir.ac.store.modules.accounts.infrastructure.persistence.memory.InMemorySessionRepository;
import ir.ac.store.modules.accounts.infrastructure.persistence.memory.InMemoryUserRepository;
import ir.ac.store.modules.accounts.infrastructure.security.Pbkdf2PasswordHasher;
import ir.ac.store.modules.cart.api.CartApi;
import ir.ac.store.modules.cart.application.usecase.CartService;
import ir.ac.store.modules.cart.infrastructure.persistence.memory.InMemoryCartRepository;
import ir.ac.store.modules.catalog.api.CatalogApi;
import ir.ac.store.modules.catalog.application.usecase.CatalogService;
import ir.ac.store.modules.catalog.infrastructure.persistence.memory.InMemoryCategoryRepository;
import ir.ac.store.modules.catalog.infrastructure.persistence.memory.InMemoryProductRepository;
import ir.ac.store.modules.feedback.api.FeedbackApi;
import ir.ac.store.modules.feedback.application.usecase.FeedbackService;
import ir.ac.store.modules.feedback.infrastructure.persistence.memory.InMemoryRatingRepository;
import ir.ac.store.modules.feedback.infrastructure.persistence.memory.InMemoryReviewRepository;
import ir.ac.store.modules.inventory.api.InventoryApi;
import ir.ac.store.modules.inventory.application.usecase.InventoryService;
import ir.ac.store.modules.inventory.infrastructure.persistence.memory.InMemoryStockMovementRepository;
import ir.ac.store.modules.inventory.infrastructure.persistence.memory.InMemoryStockRepository;
import ir.ac.store.modules.ordering.api.OrderingApi;
import ir.ac.store.modules.ordering.application.usecase.OrderService;
import ir.ac.store.modules.ordering.infrastructure.persistence.memory.InMemoryOrderRepository;
import ir.ac.store.modules.payment.api.PaymentApi;
import ir.ac.store.modules.payment.application.port.out.PaymentGateway;
import ir.ac.store.modules.payment.application.usecase.PaymentService;
import ir.ac.store.modules.payment.infrastructure.persistence.memory.InMemoryPaymentAttemptRepository;
import ir.ac.store.shared.kernel.Rules;
import ir.ac.store.workflows.api.CheckoutApi;
import ir.ac.store.workflows.api.PaymentFlowApi;
import ir.ac.store.workflows.api.ProductBrowsingApi;
import ir.ac.store.workflows.api.ProductManagementApi;
import ir.ac.store.workflows.application.usecase.CheckoutUseCase;
import ir.ac.store.workflows.application.usecase.OrderPaymentService;
import ir.ac.store.workflows.application.usecase.ProductBrowsingService;
import ir.ac.store.workflows.application.usecase.ProductManagementService;
import ir.ac.store.workflows.infrastructure.integration.AccountsAdapter;
import ir.ac.store.workflows.infrastructure.integration.CartAdapter;
import ir.ac.store.workflows.infrastructure.integration.CatalogAdapter;
import ir.ac.store.workflows.infrastructure.integration.FeedbackAdapter;
import ir.ac.store.workflows.infrastructure.integration.InventoryAdapter;
import ir.ac.store.workflows.infrastructure.integration.OrderingAdapter;
import ir.ac.store.workflows.infrastructure.integration.PaymentAdapter;
import ir.ac.store.workflows.infrastructure.transaction.InMemoryUnitOfWork;
import java.time.Clock;
import java.util.List;

/** Composition root. Only public module/workflow contracts escape this class. */
public final class Shop {
    public final AuthenticationApi auth;
    public final AccountsApi users;
    public final CatalogApi catalog;
    public final InventoryApi inventory;
    public final CartApi carts;
    public final OrderingApi orders;
    public final FeedbackApi feedback;
    public final CheckoutApi checkout;
    public final PaymentFlowApi payments;
    public final ProductManagementApi products;
    public final ProductBrowsingApi browsing;

    public Shop(Clock clock, PaymentGateway gateway, RecoveryChannel recoveryChannel, int maxReviewLength) {
        Rules.required(clock, "Clock"); Rules.required(gateway, "Payment gateway");
        var userRepo = new InMemoryUserRepository();
        var sessionRepo = new InMemorySessionRepository();
        var recoveryRepo = new InMemoryRecoveryRepository();
        var productRepo = new InMemoryProductRepository();
        var categoryRepo = new InMemoryCategoryRepository();
        var stockRepo = new InMemoryStockRepository();
        var movementRepo = new InMemoryStockMovementRepository();
        var cartRepo = new InMemoryCartRepository();
        var orderRepo = new InMemoryOrderRepository();
        var attemptRepo = new InMemoryPaymentAttemptRepository();
        var reviewRepo = new InMemoryReviewRepository();
        var ratingRepo = new InMemoryRatingRepository();
        var accounts = new AccountsService(userRepo, sessionRepo, recoveryRepo, new Pbkdf2PasswordHasher(), recoveryChannel, clock);
        auth = accounts; users = accounts;
        catalog = new CatalogService(productRepo, categoryRepo,
                new ir.ac.store.modules.catalog.infrastructure.integration.AccountsAccessAdapter(auth), clock);
        inventory = new InventoryService(stockRepo, movementRepo,
                new ir.ac.store.modules.inventory.infrastructure.integration.AccountsAccessAdapter(auth), clock);
        carts = new CartService(cartRepo,
                new ir.ac.store.modules.cart.infrastructure.integration.AccountsAccessAdapter(auth),
                new ir.ac.store.modules.cart.infrastructure.integration.CatalogProductAdapter(catalog),
                new ir.ac.store.modules.cart.infrastructure.integration.InventoryStockAdapter(inventory));
        orders = new OrderService(orderRepo,
                new ir.ac.store.modules.ordering.infrastructure.integration.AccountsAccessAdapter(auth), clock);
        PaymentApi paymentModule = new PaymentService(attemptRepo,
                new ir.ac.store.modules.payment.infrastructure.integration.AccountsAccessAdapter(auth), gateway, clock);
        feedback = new FeedbackService(reviewRepo, ratingRepo,
                new ir.ac.store.modules.feedback.infrastructure.integration.AccountsAccessAdapter(auth),
                new ir.ac.store.modules.feedback.infrastructure.integration.CatalogProductAdapter(catalog),
                new ir.ac.store.modules.feedback.infrastructure.integration.OrderingPurchaseHistoryAdapter(orders),
                new ir.ac.store.modules.feedback.infrastructure.integration.AccountsAuthorAdapter(users), clock, maxReviewLength);
        var unitOfWork = new InMemoryUnitOfWork(List.of(userRepo, sessionRepo, recoveryRepo, productRepo, categoryRepo,
                stockRepo, movementRepo, cartRepo, orderRepo, attemptRepo, reviewRepo, ratingRepo));
        var catalogPort = new CatalogAdapter(catalog);
        var inventoryPort = new InventoryAdapter(inventory);
        var orderingPort = new OrderingAdapter(orders);
        checkout = new CheckoutUseCase(new AccountsAdapter(users), new CartAdapter(carts), catalogPort, inventoryPort, orderingPort, unitOfWork);
        payments = new OrderPaymentService(orderingPort, catalogPort, inventoryPort, new PaymentAdapter(paymentModule), unitOfWork);
        products = new ProductManagementService(catalogPort, inventoryPort, unitOfWork);
        browsing = new ProductBrowsingService(catalogPort, inventoryPort, orderingPort, new FeedbackAdapter(feedback));
    }
}
