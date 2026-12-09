package com.cauaporto.bytecommerce.facade;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.exception.OrderNotFoundException;
import com.cauaporto.bytecommerce.exception.OrderValidationException;
import com.cauaporto.bytecommerce.model.BoletoPaymentData;
import com.cauaporto.bytecommerce.model.CardPaymentData;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderStatus;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PaymentStatus;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import com.cauaporto.bytecommerce.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static com.cauaporto.bytecommerce.TestData.VALID_CARD_NUMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testes de integração do fluxo completo, do cadastro ao pagamento. */
class OrderCheckoutFacadeTest {

    private OrderCheckoutFacade facade;
    private Product keyboard;
    private Product mouse;

    @BeforeEach
    void setUp() {
        facade = OrderCheckoutFacade.createDefault(AppConfig.getInstance());
        keyboard = facade.registerProduct("Teclado", new BigDecimal("299.90"), 10);
        mouse = facade.registerProduct("Mouse", new BigDecimal("149.90"), 5);
    }

    private static Map<String, Integer> items(Product product, int quantity) {
        Map<String, Integer> items = new LinkedHashMap<>();
        items.put(product.getId(), quantity);
        return items;
    }

    private static PixPaymentData pix(String balance) {
        return new PixPaymentData("cliente@email.com", new BigDecimal(balance));
    }

    private static CardPaymentData card(String limit, int installments) {
        return new CardPaymentData("CLIENTE TESTE", VALID_CARD_NUMBER, new BigDecimal(limit), installments);
    }

    @Test
    void catalog_registersAndQueriesProducts() {
        assertEquals(2, facade.listProducts().size());
        assertEquals("Teclado", facade.findProduct(keyboard.getId()).getName());
    }

    @Test
    void checkout_withPix_paysTheOrderAppliesDiscountAndDiscountsStock() {
        Map<String, Integer> items = items(keyboard, 1);
        items.put(mouse.getId(), 2);
        Order order = facade.createOrder("Ana Souza", items);
        assertEquals(new BigDecimal("599.70"), order.getTotal());

        PaymentResult result = facade.checkout(order.getId(), pix("2000"));

        assertEquals(PaymentStatus.APPROVED, result.status());
        assertEquals(new BigDecimal("29.99"), result.discount());
        assertEquals(new BigDecimal("569.71"), result.finalAmount());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(9, keyboard.getStock());
        assertEquals(3, mouse.getStock());
    }

    @Test
    void checkout_withCard_approvesInInstallments() {
        Order order = facade.createOrder("Bruno", items(keyboard, 2));
        PaymentResult result = facade.checkout(order.getId(), card("1000", 4));

        assertEquals(PaymentStatus.APPROVED, result.status());
        assertEquals(PaymentMethod.CARTAO, result.method());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(8, keyboard.getStock());
    }

    @Test
    void checkout_withBoleto_leavesTheOrderAwaitingPaymentAndReservesStock() {
        Order order = facade.createOrder("Carla", items(keyboard, 1));
        PaymentResult result = facade.checkout(order.getId(), new BoletoPaymentData("123.456.789-09"));

        assertEquals(PaymentStatus.PENDING, result.status());
        assertEquals(OrderStatus.AWAITING_PAYMENT, order.getStatus());
        assertEquals(9, keyboard.getStock());
    }

    @Test
    void checkout_refusedPayment_keepsOrderOpenAndStockUntouched_thenAllowsRetry() {
        Order order = facade.createOrder("Diego", items(keyboard, 1));

        PaymentResult refused = facade.checkout(order.getId(), card("100", 1));
        assertEquals(PaymentStatus.REFUSED, refused.status());
        assertEquals(OrderStatus.PAYMENT_REFUSED, order.getStatus());
        assertEquals(10, keyboard.getStock());
        assertEquals(1, facade.findPaymentHistory(order.getId()).size());

        PaymentResult approved = facade.checkout(order.getId(), pix("1000"));
        assertEquals(PaymentStatus.APPROVED, approved.status());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(9, keyboard.getStock());

        assertEquals(2, facade.findPaymentHistory(order.getId()).size());
        assertEquals(PaymentMethod.PIX, facade.findPaymentResult(order.getId()).orElseThrow().method());
    }

    @Test
    void checkout_pixWithInsufficientBalance_isRefused() {
        Order order = facade.createOrder("Elisa", items(keyboard, 1));
        PaymentResult result = facade.checkout(order.getId(), pix("10"));
        assertEquals(PaymentStatus.REFUSED, result.status());
        assertTrue(result.message().contains("Saldo insuficiente"));
        assertEquals(OrderStatus.PAYMENT_REFUSED, order.getStatus());
    }

    @Test
    void checkout_paidOrder_cannotBePaidTwice() {
        Order order = facade.createOrder("Fábio", items(keyboard, 1));
        facade.checkout(order.getId(), pix("1000"));

        OrderValidationException exception = assertThrows(OrderValidationException.class,
                () -> facade.checkout(order.getId(), pix("1000")));
        assertEquals("OrderStatusValidationHandler", exception.getValidatorName());
        assertEquals(9, keyboard.getStock());
        assertEquals(1, facade.findPaymentHistory(order.getId()).size());
    }

    @Test
    void checkout_emptyOrder_isRejectedBeforeAnyPaymentIsProcessed() {
        Order order = facade.createOrder("Gabi", null);

        OrderValidationException exception = assertThrows(OrderValidationException.class,
                () -> facade.checkout(order.getId(), pix("1000")));

        assertEquals("EmptyOrderValidationHandler", exception.getValidatorName());
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertTrue(facade.findPaymentResult(order.getId()).isEmpty());
    }

    @Test
    void checkout_orderBelowMinimumValue_isRejected() {
        Product cheap = facade.registerProduct("Adesivo", new BigDecimal("4.50"), 100);
        Order order = facade.createOrder("Hugo", items(cheap, 1));
        OrderValidationException exception = assertThrows(OrderValidationException.class,
                () -> facade.checkout(order.getId(), pix("100")));
        assertEquals("MinimumValueValidationHandler", exception.getValidatorName());
    }

    @Test
    void checkout_secondOrderCompetingForTheSameStock_isRejected() {
        Order first = facade.createOrder("Ana", items(mouse, 4));
        Order second = facade.createOrder("Bia", items(mouse, 4));

        facade.checkout(first.getId(), pix("5000"));
        assertEquals(1, mouse.getStock());

        OrderValidationException exception = assertThrows(OrderValidationException.class,
                () -> facade.checkout(second.getId(), pix("5000")));
        assertEquals("StockValidationHandler", exception.getValidatorName());
        assertEquals(OrderStatus.CREATED, second.getStatus());
        assertEquals(1, mouse.getStock());
    }

    @Test
    void checkout_withInvalidPaymentData_failsWithoutChangingOrderOrStock() {
        Order order = facade.createOrder("Iara", items(keyboard, 1));

        assertThrows(InvalidPaymentDataException.class, () -> facade.checkout(order.getId(),
                new CardPaymentData("IARA", "1234 5678 9012 3456", new BigDecimal("1000"), 1)));
        assertThrows(InvalidPaymentDataException.class, () -> facade.checkout(order.getId(), null));
        assertThrows(InvalidPaymentDataException.class,
                () -> facade.checkout(order.getId(), new BoletoPaymentData("123")));

        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(10, keyboard.getStock());
        assertTrue(facade.findPaymentHistory(order.getId()).isEmpty());
    }

    @Test
    void unknownOrder_isReportedByEveryOperation() {
        assertThrows(OrderNotFoundException.class, () -> facade.checkout("ORD-9999", pix("1000")));
        assertThrows(OrderNotFoundException.class, () -> facade.findPaymentResult("ORD-9999"));
        assertThrows(OrderNotFoundException.class, () -> facade.findPaymentHistory("ORD-9999"));
        assertThrows(OrderNotFoundException.class, () -> facade.validateOrder("ORD-9999"));
        assertThrows(OrderNotFoundException.class, () -> facade.findOrder("ORD-9999"));
    }

    @Test
    void findPaymentResult_isEmptyBeforeCheckoutAndFilledAfter() {
        Order order = facade.createOrder("João", items(keyboard, 1));
        assertEquals(Optional.empty(), facade.findPaymentResult(order.getId()));

        PaymentResult result = facade.checkout(order.getId(), pix("1000"));
        assertEquals(result, facade.findPaymentResult(order.getId()).orElseThrow());
    }

    @Test
    void validateOrder_runsTheChainWithoutPayingOrChangingAnything() {
        Order valid = facade.createOrder("Karen", items(keyboard, 1));
        facade.validateOrder(valid.getId());
        assertEquals(OrderStatus.CREATED, valid.getStatus());
        assertEquals(10, keyboard.getStock());

        Order empty = facade.createOrder("Leo", null);
        assertThrows(OrderValidationException.class, () -> facade.validateOrder(empty.getId()));
    }

    @Test
    void placeAndCheckout_createsAndPaysInASingleCall() {
        PaymentResult result = facade.placeAndCheckout("Marta", items(keyboard, 3), pix("5000"));

        assertEquals(PaymentStatus.APPROVED, result.status());
        assertEquals(1, facade.listOrders().size());
        assertEquals(OrderStatus.PAID, facade.listOrders().get(0).getStatus());
        assertEquals(7, keyboard.getStock());
    }
}
