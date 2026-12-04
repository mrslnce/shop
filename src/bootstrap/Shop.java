package bootstrap;

import modules.accounts.api.AccountsApi;
import modules.accounts.api.AuthenticationApi;
import modules.accounts.application.port.out.RecoveryChannel;
import modules.accounts.application.usecase.AccountsService;
import modules.accounts.infrastructure.persistence.memory.InMemoryRecoveryRepository;
import modules.accounts.infrastructure.persistence.memory.InMemorySessionRepository;
import modules.accounts.infrastructure.persistence.memory.InMemoryUserRepository;
import modules.accounts.infrastructure.security.Pbkdf2PasswordHasher;
import modules.cart.api.CartApi;
import modules.cart.application.usecase.CartService;
import modules.cart.infrastructure.persistence.memory.InMemoryCartRepository;
import modules.catalog.api.CatalogApi;
import modules.catalog.application.usecase.CatalogService;
import modules.catalog.infrastructure.persistence.memory.InMemoryCategoryRepository;
import modules.catalog.infrastructure.persistence.memory.InMemoryProductRepository;
import modules.feedback.api.FeedbackApi;
import modules.feedback.application.usecase.FeedbackService;
import modules.feedback.infrastructure.persistence.memory.InMemoryRatingRepository;
import modules.feedback.infrastructure.persistence.memory.InMemoryReviewRepository;
import modules.inventory.api.InventoryApi;
import modules.inventory.application.usecase.InventoryService;
import modules.inventory.infrastructure.persistence.memory.InMemoryStockMovementRepository;
import modules.inventory.infrastructure.persistence.memory.InMemoryStockRepository;
import modules.ordering.api.OrderingApi;
import modules.ordering.application.usecase.OrderService;
import modules.ordering.infrastructure.persistence.memory.InMemoryOrderRepository;
import modules.payment.api.PaymentApi;
import modules.payment.application.port.out.PaymentGateway;
import modules.payment.application.usecase.PaymentService;
import modules.payment.infrastructure.persistence.memory.InMemoryPaymentAttemptRepository;
import shared.kernel.Rules;
import workflows.api.CheckoutApi;
import workflows.api.PaymentFlowApi;
import workflows.api.ProductBrowsingApi;
import workflows.api.ProductManagementApi;
import workflows.application.usecase.CheckoutUseCase;
import workflows.application.usecase.OrderPaymentService;
import workflows.application.usecase.ProductBrowsingService;
import workflows.application.usecase.ProductManagementService;
import workflows.infrastructure.integration.AccountsAdapter;
import workflows.infrastructure.integration.CartAdapter;
import workflows.infrastructure.integration.CatalogAdapter;
import workflows.infrastructure.integration.FeedbackAdapter;
import workflows.infrastructure.integration.InventoryAdapter;
import workflows.infrastructure.integration.OrderingAdapter;
import workflows.infrastructure.integration.PaymentAdapter;
import workflows.infrastructure.transaction.InMemoryUnitOfWork;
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
                new modules.catalog.infrastructure.integration.AccountsAccessAdapter(auth), clock);
        inventory = new InventoryService(stockRepo, movementRepo,
                new modules.inventory.infrastructure.integration.AccountsAccessAdapter(auth), clock);
        carts = new CartService(cartRepo,
                new modules.cart.infrastructure.integration.AccountsAccessAdapter(auth),
                new modules.cart.infrastructure.integration.CatalogProductAdapter(catalog),
                new modules.cart.infrastructure.integration.InventoryStockAdapter(inventory));
        orders = new OrderService(orderRepo,
                new modules.ordering.infrastructure.integration.AccountsAccessAdapter(auth), clock);
        PaymentApi paymentModule = new PaymentService(attemptRepo,
                new modules.payment.infrastructure.integration.AccountsAccessAdapter(auth), gateway, clock);
        feedback = new FeedbackService(reviewRepo, ratingRepo,
                new modules.feedback.infrastructure.integration.AccountsAccessAdapter(auth),
                new modules.feedback.infrastructure.integration.CatalogProductAdapter(catalog),
                new modules.feedback.infrastructure.integration.OrderingPurchaseHistoryAdapter(orders),
                new modules.feedback.infrastructure.integration.AccountsAuthorAdapter(users), clock, maxReviewLength);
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
