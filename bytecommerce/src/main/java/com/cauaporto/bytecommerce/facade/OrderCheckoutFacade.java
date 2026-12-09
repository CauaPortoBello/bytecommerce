package com.cauaporto.bytecommerce.facade;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.factory.PaymentProcessorFactoryRegistry;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.Product;
import com.cauaporto.bytecommerce.service.OrderService;
import com.cauaporto.bytecommerce.service.PaymentService;
import com.cauaporto.bytecommerce.service.ProductService;
import com.cauaporto.bytecommerce.validation.OrderValidationChain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Padrão <b>Facade</b>: interface única e simples para o cliente do sistema. Esconde a coordenação entre
 * produtos, pedidos, cadeia de validação, pagamento e baixa de estoque.
 */
public class OrderCheckoutFacade {

    private final ProductService productService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final OrderValidationChain validationChain;

    public OrderCheckoutFacade(ProductService productService, OrderService orderService,
                               PaymentService paymentService, OrderValidationChain validationChain) {
        this.productService = productService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.validationChain = validationChain;
    }

    /** Monta a fachada com todos os componentes padrão, parametrizados por {@link AppConfig}. */
    public static OrderCheckoutFacade createDefault(AppConfig config) {
        ProductService productService = new ProductService();
        OrderService orderService = new OrderService(productService);
        PaymentService paymentService = new PaymentService(new PaymentProcessorFactoryRegistry(config));
        return new OrderCheckoutFacade(productService, orderService, paymentService,
                OrderValidationChain.createDefault(config));
    }

    public Product registerProduct(String name, BigDecimal price, int stock) {
        return productService.register(name, price, stock);
    }

    public Product findProduct(String productId) {
        return productService.findById(productId);
    }

    public List<Product> listProducts() {
        return productService.listAll();
    }

    public Order createOrder(String customerName, Map<String, Integer> itemsByProductId) {
        return orderService.createOrder(customerName, itemsByProductId);
    }

    public Order findOrder(String orderId) {
        return orderService.findById(orderId);
    }

    public List<Order> listOrders() {
        return orderService.listAll();
    }

    /** Executa apenas a cadeia de validação do pedido, sem pagar. */
    public void validateOrder(String orderId) {
        validationChain.validate(orderService.findById(orderId));
    }

    /**
     * Finaliza o pedido: valida, processa o pagamento, atualiza o status e baixa o estoque.
     * <ul>
     *   <li>aprovado: pedido pago e estoque baixado;</li>
     *   <li>pendente (boleto): pedido aguardando pagamento e estoque reservado;</li>
     *   <li>recusado: pedido continua aberto, sem baixa de estoque, e pode ser pago novamente.</li>
     * </ul>
     *
     * @throws com.cauaporto.bytecommerce.exception.OrderValidationException   se o pedido for reprovado
     * @throws com.cauaporto.bytecommerce.exception.InvalidPaymentDataException se os dados de pagamento forem inválidos
     */
    public PaymentResult checkout(String orderId, PaymentData paymentData) {
        Order order = orderService.findById(orderId);
        validationChain.validate(order);

        PaymentResult result = paymentService.process(order, paymentData);
        switch (result.status()) {
            case APPROVED -> {
                order.markPaid();
                productService.decreaseStock(order);
            }
            case PENDING -> {
                order.markAwaitingPayment();
                productService.decreaseStock(order);
            }
            case REFUSED -> order.markPaymentRefused();
        }
        return result;
    }

    /** Cria o pedido e o finaliza em uma única chamada. */
    public PaymentResult placeAndCheckout(String customerName, Map<String, Integer> itemsByProductId,
                                          PaymentData paymentData) {
        Order order = createOrder(customerName, itemsByProductId);
        return checkout(order.getId(), paymentData);
    }

    /** Consulta o resultado do processamento de pagamento mais recente do pedido. */
    public Optional<PaymentResult> findPaymentResult(String orderId) {
        orderService.findById(orderId);
        return paymentService.findLatestResult(orderId);
    }

    /** Consulta todas as tentativas de pagamento do pedido. */
    public List<PaymentResult> findPaymentHistory(String orderId) {
        orderService.findById(orderId);
        return paymentService.findHistory(orderId);
    }
}
