package com.cauaporto.bytecommerce;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.facade.OrderCheckoutFacade;
import com.cauaporto.bytecommerce.factory.BoletoProcessorFactory;
import com.cauaporto.bytecommerce.factory.CreditCardProcessorFactory;
import com.cauaporto.bytecommerce.factory.PaymentProcessorFactory;
import com.cauaporto.bytecommerce.factory.PixProcessorFactory;
import com.cauaporto.bytecommerce.model.BoletoPaymentData;
import com.cauaporto.bytecommerce.model.CardPaymentData;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderStatus;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PaymentStatus;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import com.cauaporto.bytecommerce.model.Product;
import com.cauaporto.bytecommerce.strategy.BoletoPaymentStrategy;
import com.cauaporto.bytecommerce.strategy.CreditCardPaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PixPaymentStrategy;
import com.cauaporto.bytecommerce.validation.AbstractOrderValidationHandler;
import com.cauaporto.bytecommerce.validation.OrderValidationChain;
import com.cauaporto.bytecommerce.validation.OrderValidationHandler;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.cauaporto.bytecommerce.TestData.VALID_CARD_NUMBER;
import static com.cauaporto.bytecommerce.TestData.orderOf200;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Verifica o comportamento de cada Design Pattern aplicado no projeto. */
class DesignPatternsTest {

    private final AppConfig config = AppConfig.getInstance();

    @Test
    void singleton_everyCallerSharesTheSameConfiguration() {
        AppConfig first = AppConfig.getInstance();
        AppConfig second = AppConfig.getInstance();
        assertSame(first, second);
        assertEquals(first.getPixDiscountPercent(), second.getPixDiscountPercent());
    }

    @Test
    void strategy_sameOrderIsPaidDifferentlyThroughTheSameInterface() {
        Order order = orderOf200();
        PaymentStrategy pix = new PixPaymentStrategy(new BigDecimal("5"));
        PaymentStrategy card = new CreditCardPaymentStrategy(12);
        PaymentStrategy boleto = new BoletoPaymentStrategy(3);

        PaymentResult pixResult = pix.pay(order, new PixPaymentData("chave", new BigDecimal("500")));
        PaymentResult cardResult = card.pay(order,
                new CardPaymentData("ANA", VALID_CARD_NUMBER, new BigDecimal("500"), 2));
        PaymentResult boletoResult = boleto.pay(order, new BoletoPaymentData("12345678909"));

        assertEquals(PaymentStatus.APPROVED, pixResult.status());
        assertEquals(new BigDecimal("190.00"), pixResult.finalAmount());
        assertEquals(PaymentStatus.APPROVED, cardResult.status());
        assertEquals(new BigDecimal("200.00"), cardResult.finalAmount());
        assertEquals(PaymentStatus.PENDING, boletoResult.status());
    }

    @Test
    void strategy_isChosenAtRuntimeFromThePaymentData() {
        OrderCheckoutFacade facade = OrderCheckoutFacade.createDefault(config);
        Product product = facade.registerProduct("Item", new BigDecimal("100.00"), 10);
        Map<String, Integer> items = new LinkedHashMap<>();
        items.put(product.getId(), 1);

        List<PaymentData> choices = List.of(
                new PixPaymentData("chave", new BigDecimal("1000")),
                new CardPaymentData("ANA", VALID_CARD_NUMBER, new BigDecimal("1000"), 1),
                new BoletoPaymentData("12345678909"));
        List<PaymentMethod> used = new ArrayList<>();
        for (PaymentData choice : choices) {
            used.add(facade.placeAndCheckout("Ana Souza", items, choice).method());
        }
        assertEquals(List.of(PaymentMethod.PIX, PaymentMethod.CARTAO, PaymentMethod.BOLETO), used);
    }

    @Test
    void factoryMethod_subclassesDecideTheConcreteStrategy() {
        PaymentProcessorFactory pix = new PixProcessorFactory(config);
        PaymentProcessorFactory card = new CreditCardProcessorFactory(config);
        PaymentProcessorFactory boleto = new BoletoProcessorFactory(config);

        assertInstanceOf(PixPaymentStrategy.class, pix.createProcessor());
        assertInstanceOf(CreditCardPaymentStrategy.class, card.createProcessor());
        assertInstanceOf(BoletoPaymentStrategy.class, boleto.createProcessor());
    }

    @Test
    void chainOfResponsibility_passesTheOrderAlongUntilSomeoneRejectsIt() {
        List<String> trace = new ArrayList<>();
        OrderValidationHandler a = handler("A", trace, false);
        OrderValidationHandler b = handler("B", trace, true);
        OrderValidationHandler c = handler("C", trace, false);
        a.setNext(b).setNext(c);

        assertThrows(RuntimeException.class, () -> new OrderValidationChain(a).validate(orderOf200()));
        assertEquals(List.of("A", "B"), trace);
    }

    @Test
    void facade_oneCallCoordinatesValidationPaymentStatusAndStock() {
        OrderCheckoutFacade facade = OrderCheckoutFacade.createDefault(config);
        Product product = facade.registerProduct("Item", new BigDecimal("100.00"), 5);
        Map<String, Integer> items = new LinkedHashMap<>();
        items.put(product.getId(), 2);

        PaymentResult result = facade.placeAndCheckout("Ana Souza", items,
                new PixPaymentData("chave", new BigDecimal("1000")));

        assertEquals(PaymentStatus.APPROVED, result.status());
        assertEquals(OrderStatus.PAID, facade.findOrder(result.orderId()).getStatus());
        assertEquals(3, product.getStock());
        assertEquals(result, facade.findPaymentResult(result.orderId()).orElseThrow());
    }

    private static OrderValidationHandler handler(String name, List<String> trace, boolean fail) {
        return new AbstractOrderValidationHandler() {
            @Override
            protected void check(Order order) {
                trace.add(name);
                if (fail) {
                    throw reject("rejeitado por " + name);
                }
            }
        };
    }
}
