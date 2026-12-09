package com.cauaporto.bytecommerce.model;

import com.cauaporto.bytecommerce.exception.InvalidOrderException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.cauaporto.bytecommerce.TestData.product;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTest {

    private Product keyboard;
    private Product mouse;
    private Order order;

    @BeforeEach
    void setUp() {
        keyboard = product("P-1", "Teclado", "299.90", 10);
        mouse = product("P-2", "Mouse", "149.90", 10);
        order = new Order("ORD-1", "  Ana  ");
    }

    @Test
    void newOrder_startsCreatedAndEmptyWithZeroTotal() {
        assertEquals("Ana", order.getCustomerName());
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertTrue(order.getItems().isEmpty());
        assertEquals(Money.ZERO, order.getTotal());
        assertTrue(order.isOpenForCheckout());
    }

    @Test
    void getTotal_sumsSubtotalsOfAllItems() {
        order.addItem(keyboard, 1);
        order.addItem(mouse, 2);
        assertEquals(new BigDecimal("599.70"), order.getTotal());
        assertEquals(new BigDecimal("299.80"), order.getItems().get(1).getSubtotal());
    }

    @Test
    void addItem_mergesQuantitiesOfTheSameProduct() {
        order.addItem(mouse, 1);
        order.addItem(mouse, 3);
        assertEquals(1, order.getItems().size());
        assertEquals(4, order.getItems().get(0).getQuantity());
        assertEquals(new BigDecimal("599.60"), order.getTotal());
    }

    @Test
    void addItem_rejectsInvalidArguments() {
        assertThrows(InvalidOrderException.class, () -> order.addItem(keyboard, 0));
        assertThrows(InvalidOrderException.class, () -> order.addItem(keyboard, -2));
        assertThrows(InvalidOrderException.class, () -> order.addItem(null, 1));
        assertTrue(order.getItems().isEmpty());
    }

    @Test
    void getItems_isUnmodifiableAndKeepsInsertionOrder() {
        order.addItem(keyboard, 1);
        order.addItem(mouse, 1);
        List<OrderItem> items = order.getItems();
        assertEquals("Teclado", items.get(0).getProduct().getName());
        assertEquals("Mouse", items.get(1).getProduct().getName());
        assertThrows(UnsupportedOperationException.class, () -> items.remove(0));
    }

    @Test
    void constructor_rejectsBlankIdAndNormalizesNullCustomer() {
        assertThrows(InvalidOrderException.class, () -> new Order(" ", "Ana"));
        assertEquals("", new Order("ORD-2", null).getCustomerName());
    }

    @Test
    void statusTransitions_followTheOrderLifecycle() {
        order.addItem(keyboard, 1);
        order.markPaymentRefused();
        assertEquals(OrderStatus.PAYMENT_REFUSED, order.getStatus());
        assertTrue(order.isOpenForCheckout());

        order.markPaid();
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertFalse(order.isOpenForCheckout());
    }

    @Test
    void closedOrder_cannotBeChangedAgain() {
        order.addItem(keyboard, 1);
        order.markAwaitingPayment();
        assertEquals(OrderStatus.AWAITING_PAYMENT, order.getStatus());
        assertThrows(InvalidOrderException.class, () -> order.addItem(mouse, 1));
        assertThrows(InvalidOrderException.class, order::markPaid);
        assertThrows(InvalidOrderException.class, order::markPaymentRefused);
    }
}
