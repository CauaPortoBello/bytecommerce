package com.cauaporto.bytecommerce;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.exception.ByteCommerceException;
import com.cauaporto.bytecommerce.facade.OrderCheckoutFacade;
import com.cauaporto.bytecommerce.model.BoletoPaymentData;
import com.cauaporto.bytecommerce.model.CardPaymentData;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderItem;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import com.cauaporto.bytecommerce.model.Product;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Demonstração do fluxo completo do ByteCommerce (todos os pagamentos são simulações didáticas). */
public final class Main {

    private static final AppConfig CONFIG = AppConfig.getInstance();

    private Main() {
    }

    public static void main(String[] args) {
        OrderCheckoutFacade facade = OrderCheckoutFacade.createDefault(CONFIG);

        title(CONFIG.getStoreName() + " - Sistema de Gestão de Pedidos e Pagamentos");

        title("1. Cadastro de produtos");
        Product keyboard = facade.registerProduct("Teclado Mecânico", new BigDecimal("299.90"), 10);
        Product mouse = facade.registerProduct("Mouse Gamer", new BigDecimal("149.90"), 15);
        Product monitor = facade.registerProduct("Monitor 24\"", new BigDecimal("899.00"), 5);
        Product cable = facade.registerProduct("Cabo HDMI", new BigDecimal("29.90"), 50);
        facade.listProducts().forEach(product -> System.out.println("  " + describe(product)));

        title("2. Pedido pago com PIX");
        Order pixOrder = facade.createOrder("Ana Souza", items(keyboard, 1, mouse, 2));
        showOrder(pixOrder);
        run(() -> facade.checkout(pixOrder.getId(), new PixPaymentData("ana@email.com", new BigDecimal("2000.00"))));

        title("3. Pedido no cartão: limite insuficiente e nova tentativa");
        Order cardOrder = facade.createOrder("Bruno Lima", items(monitor, 1, cable, 3));
        showOrder(cardOrder);
        run(() -> facade.checkout(cardOrder.getId(),
                new CardPaymentData("BRUNO LIMA", "4111 1111 1111 1111", new BigDecimal("500.00"), 1)));
        run(() -> facade.checkout(cardOrder.getId(),
                new CardPaymentData("BRUNO LIMA", "4111 1111 1111 1111", new BigDecimal("3000.00"), 3)));

        title("4. Pedido com boleto");
        Order boletoOrder = facade.createOrder("Carla Dias", items(cable, 2, mouse, 1));
        showOrder(boletoOrder);
        run(() -> facade.checkout(boletoOrder.getId(), new BoletoPaymentData("123.456.789-09")));

        title("5. Situações inválidas tratadas");
        Order emptyOrder = facade.createOrder("Diego Alves", null);
        attempt("Pedido sem itens", () -> facade.checkout(emptyOrder.getId(),
                new PixPaymentData("diego@email.com", new BigDecimal("100.00"))));
        Order tooMany = facade.createOrder("Elisa Rocha", items(cable, 11));
        attempt("Quantidade acima do limite", () -> facade.checkout(tooMany.getId(),
                new PixPaymentData("elisa@email.com", new BigDecimal("1000.00"))));
        attempt("Produto inexistente", () -> facade.createOrder("Fábio Nunes", items("PROD-999", 1)));
        Order invalidCard = facade.createOrder("Gabriela Reis", items(cable, 1));
        attempt("Cartão com número inválido", () -> facade.checkout(invalidCard.getId(),
                new CardPaymentData("GABRIELA REIS", "1234 5678 9012 3456", new BigDecimal("1000.00"), 1)));
        attempt("Pedido já pago", () -> facade.checkout(pixOrder.getId(),
                new PixPaymentData("ana@email.com", new BigDecimal("2000.00"))));

        title("6. Consulta de pedidos e resultados de pagamento");
        for (Order order : facade.listOrders()) {
            String payment = facade.findPaymentResult(order.getId())
                    .map(result -> result.method().getDisplayName() + " / " + result.status().getDescription())
                    .orElse("sem pagamento processado");
            System.out.printf("  %s | %-13s | %-12s | %-22s | %s%n", order.getId(), order.getCustomerName(),
                    CONFIG.formatMoney(order.getTotal()), order.getStatus().getDescription(), payment);
        }

        title("7. Estoque final");
        facade.listProducts().forEach(product -> System.out.println("  " + describe(product)));
    }

    private static Map<String, Integer> items(Product first, int firstQuantity) {
        return items(first.getId(), firstQuantity);
    }

    private static Map<String, Integer> items(String productId, int quantity) {
        Map<String, Integer> items = new LinkedHashMap<>();
        items.put(productId, quantity);
        return items;
    }

    private static Map<String, Integer> items(Product first, int firstQuantity, Product second, int secondQuantity) {
        Map<String, Integer> items = items(first, firstQuantity);
        items.put(second.getId(), secondQuantity);
        return items;
    }

    private static void run(CheckoutAction action) {
        PaymentResult result = action.execute();
        System.out.printf("  Pagamento %s - %s%n", result.status().getDescription().toUpperCase(), result.message());
        System.out.printf("    Método: %s | Total: %s | Desconto: %s | A pagar: %s | Transação: %s%n",
                result.method().getDisplayName(), CONFIG.formatMoney(result.originalAmount()),
                CONFIG.formatMoney(result.discount()), CONFIG.formatMoney(result.finalAmount()),
                result.transactionCode());
    }

    private static void attempt(String description, Runnable action) {
        try {
            action.run();
            System.out.println("  [INESPERADO] " + description + ": nenhuma falha ocorreu.");
        } catch (ByteCommerceException e) {
            System.out.println("  [ERRO TRATADO] " + description + " -> " + e.getMessage());
        }
    }

    private static void showOrder(Order order) {
        System.out.println("  " + order.getId() + " (" + order.getCustomerName() + ")");
        for (OrderItem item : order.getItems()) {
            System.out.printf("    %dx %s = %s%n", item.getQuantity(), item.getProduct().getName(),
                    CONFIG.formatMoney(item.getSubtotal()));
        }
        System.out.println("    Total: " + CONFIG.formatMoney(order.getTotal()));
    }

    private static String describe(Product product) {
        return String.format("%s | %-18s | %-10s | estoque: %d", product.getId(), product.getName(),
                CONFIG.formatMoney(product.getPrice()), product.getStock());
    }

    private static void title(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }

    /** Ação de finalização que pode falhar com uma exceção de negócio. */
    @FunctionalInterface
    private interface CheckoutAction {
        PaymentResult execute();
    }
}
