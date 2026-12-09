package com.cauaporto.bytecommerce.service;

import com.cauaporto.bytecommerce.exception.InvalidOrderException;
import com.cauaporto.bytecommerce.exception.OrderNotFoundException;
import com.cauaporto.bytecommerce.exception.ProductNotFoundException;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderStatus;
import com.cauaporto.bytecommerce.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderServiceTest {

    private ProductService productService;
    private OrderService orderService;
    private Product keyboard;
    private Product mouse;

    @BeforeEach
    void setUp() {
        productService = new ProductService();
        orderService = new OrderService(productService);
        keyboard = productService.register("Teclado", new BigDecimal("299.90"), 10);
        mouse = productService.register("Mouse", new BigDecimal("149.90"), 10);
    }

    @Test
    void createOrder_withMultipleProductsCalculatesTotalAutomatically() {
        Map<String, Integer> items = new LinkedHashMap<>();
        items.put(keyboard.getId(), 1);
        items.put(mouse.getId(), 2);

        Order order = orderService.createOrder("Ana Souza", items);

        assertEquals("ORD-0001", order.getId());
        assertEquals("Ana Souza", order.getCustomerName());
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(2, order.getItems().size());
        assertEquals(new BigDecimal("599.70"), order.getTotal());
    }

    @Test
    void createOrder_acceptsNullOrEmptyItemsAsEmptyOrder() {
        assertTrue(orderService.createOrder("Ana", null).getItems().isEmpty());
        assertTrue(orderService.createOrder("Ana", new HashMap<>()).getItems().isEmpty());
    }

    @Test
    void createOrder_failsForUnknownProductWithoutStoringTheOrder() {
        Map<String, Integer> items = new HashMap<>();
        items.put("PROD-999", 1);
        assertThrows(ProductNotFoundException.class, () -> orderService.createOrder("Ana", items));
        assertTrue(orderService.listAll().isEmpty());
    }

    @Test
    void createOrder_failsForInvalidQuantities() {
        Map<String, Integer> zero = new HashMap<>();
        zero.put(keyboard.getId(), 0);
        assertThrows(InvalidOrderException.class, () -> orderService.createOrder("Ana", zero));

        Map<String, Integer> missing = new HashMap<>();
        missing.put(keyboard.getId(), null);
        assertThrows(InvalidOrderException.class, () -> orderService.createOrder("Ana", missing));
        assertTrue(orderService.listAll().isEmpty());
    }

    @Test
    void addItem_addsProductToExistingOrder() {
        Order order = orderService.createOrder("Ana", null);
        orderService.addItem(order.getId(), keyboard.getId(), 2);
        assertEquals(new BigDecimal("599.80"), order.getTotal());
    }

    @Test
    void findById_andListAll_returnStoredOrders() {
        Order first = orderService.createOrder("Ana", null);
        Order second = orderService.createOrder("Bruno", null);
        assertSame(first, orderService.findById("ORD-0001"));
        assertEquals(2, orderService.listAll().size());
        assertSame(second, orderService.listAll().get(1));
    }

    @Test
    void findById_throwsWhenOrderDoesNotExist() {
        assertThrows(OrderNotFoundException.class, () -> orderService.findById("ORD-9999"));
        assertThrows(OrderNotFoundException.class, () -> orderService.findById(null));
    }
}
