package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.exception.OrderValidationException;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.cauaporto.bytecommerce.TestData.order;
import static com.cauaporto.bytecommerce.TestData.product;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderValidationChainTest {

    private OrderValidationChain chain;
    private Product product;

    @BeforeEach
    void setUp() {
        chain = OrderValidationChain.createDefault(AppConfig.getInstance());
        product = product("P-1", "Produto", "50.00", 20);
    }

    private OrderValidationException assertRejectedBy(Class<? extends OrderValidationHandler> handler, Order order) {
        OrderValidationException exception = assertThrows(OrderValidationException.class, () -> chain.validate(order));
        assertEquals(handler.getSimpleName(), exception.getValidatorName());
        return exception;
    }

    @Test
    void validOrder_passesThroughTheWholeChain() {
        assertDoesNotThrow(() -> chain.validate(order("Ana Souza", product, 2)));
    }

    @Test
    void emptyOrder_isRejected() {
        assertRejectedBy(EmptyOrderValidationHandler.class, new Order("ORD-1", "Ana Souza"));
    }

    @Test
    void blankCustomer_isRejected() {
        assertRejectedBy(CustomerValidationHandler.class, order("   ", product, 1));
        assertRejectedBy(CustomerValidationHandler.class, order("A", product, 1));
    }

    @Test
    void quantityAboveLimitPerItem_isRejected() {
        OrderValidationException exception = assertRejectedBy(QuantityValidationHandler.class,
                order("Ana", product, 11));
        assertTrue(exception.getMessage().contains("10"));
    }

    @Test
    void tooManyDistinctProducts_isRejected() {
        Order order = new Order("ORD-1", "Ana");
        for (int i = 1; i <= 11; i++) {
            order.addItem(product("P-" + i, "Produto " + i, "10.00", 5), 1);
        }
        assertRejectedBy(QuantityValidationHandler.class, order);
    }

    @Test
    void insufficientStock_isRejected() {
        Product scarce = product("P-9", "Raro", "50.00", 2);
        OrderValidationException exception = assertRejectedBy(StockValidationHandler.class, order("Ana", scarce, 3));
        assertTrue(exception.getMessage().contains("disponível 2"));
    }

    @Test
    void totalBelowMinimum_isRejected() {
        Product cheap = product("P-8", "Barato", "5.00", 10);
        assertRejectedBy(MinimumValueValidationHandler.class, order("Ana", cheap, 1));
        assertDoesNotThrow(() -> chain.validate(order("Ana", cheap, 2)));
    }

    @Test
    void alreadyPaidOrder_isRejected() {
        Order order = order("Ana", product, 1);
        order.markPaid();
        assertRejectedBy(OrderStatusValidationHandler.class, order);
    }

    @Test
    void chain_stopsAtTheFirstFailingHandlerInConfiguredOrder() {
        Order order = new Order("ORD-1", "");
        assertRejectedBy(CustomerValidationHandler.class, order);
    }

    @Test
    void customHandlers_runInOrderAndStopAtFirstFailure() {
        List<String> calls = new ArrayList<>();
        OrderValidationHandler first = recording("first", calls, false);
        OrderValidationHandler second = recording("second", calls, true);
        OrderValidationHandler third = recording("third", calls, false);
        assertSame(second, first.setNext(second));
        second.setNext(third);

        Order order = order("Ana", product, 1);
        assertThrows(OrderValidationException.class, () -> new OrderValidationChain(first).validate(order));
        assertEquals(List.of("first", "second"), calls);
    }

    @Test
    void customHandlers_allRunWhenEveryoneApproves() {
        List<String> calls = new ArrayList<>();
        OrderValidationHandler first = recording("first", calls, false);
        first.setNext(recording("second", calls, false)).setNext(recording("third", calls, false));
        new OrderValidationChain(first).validate(order("Ana", product, 1));
        assertEquals(List.of("first", "second", "third"), calls);
    }

    @Test
    void handlersWithCustomLimits_applyTheirOwnRules() {
        QuantityValidationHandler strict = new QuantityValidationHandler(1, 2);
        MinimumValueValidationHandler minimum = new MinimumValueValidationHandler(new BigDecimal("500.00"));
        assertThrows(OrderValidationException.class, () -> strict.validate(order("Ana", product, 3)));
        assertThrows(OrderValidationException.class, () -> minimum.validate(order("Ana", product, 2)));
        assertDoesNotThrow(() -> strict.validate(order("Ana", product, 2)));
    }

    @Test
    void chain_requiresFirstHandlerAndOrder() {
        assertThrows(NullPointerException.class, () -> new OrderValidationChain(null));
        assertThrows(NullPointerException.class, () -> chain.validate(null));
    }

    private static OrderValidationHandler recording(String name, List<String> calls, boolean fail) {
        return new AbstractOrderValidationHandler() {
            @Override
            protected void check(Order order) {
                calls.add(name);
                if (fail) {
                    throw reject("falhou em " + name);
                }
            }
        };
    }
}
