package com.cauaporto.bytecommerce.service;

import com.cauaporto.bytecommerce.exception.InvalidProductException;
import com.cauaporto.bytecommerce.exception.ProductNotFoundException;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductServiceTest {

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService();
    }

    @Test
    void register_generatesSequentialIdsAndStoresProduct() {
        Product first = service.register("Teclado", new BigDecimal("299.90"), 10);
        Product second = service.register("Mouse", new BigDecimal("149.90"), 5);
        assertEquals("PROD-001", first.getId());
        assertEquals("PROD-002", second.getId());
        assertSame(first, service.findById("PROD-001"));
    }

    @Test
    void register_rejectsInvalidDataWithoutConsumingAnId() {
        assertThrows(InvalidProductException.class, () -> service.register("", new BigDecimal("10"), 1));
        assertThrows(InvalidProductException.class, () -> service.register("Item", new BigDecimal("0"), 1));
        assertThrows(InvalidProductException.class, () -> service.register("Item", new BigDecimal("10"), -1));
        assertTrue(service.listAll().isEmpty());
        assertEquals("PROD-001", service.register("Item", new BigDecimal("10"), 1).getId());
    }

    @Test
    void findById_throwsWhenProductDoesNotExist() {
        assertThrows(ProductNotFoundException.class, () -> service.findById("PROD-404"));
        assertThrows(ProductNotFoundException.class, () -> service.findById(null));
    }

    @Test
    void listAll_returnsProductsInRegistrationOrderAndIsUnmodifiable() {
        service.register("Teclado", new BigDecimal("299.90"), 10);
        service.register("Mouse", new BigDecimal("149.90"), 5);
        List<Product> products = service.listAll();
        assertEquals(2, products.size());
        assertEquals("Teclado", products.get(0).getName());
        assertThrows(UnsupportedOperationException.class, () -> products.add(products.get(0)));
    }

    @Test
    void searchByName_ignoresCaseAndMatchesPartialNames() {
        service.register("Teclado Mecânico", new BigDecimal("299.90"), 10);
        service.register("Mouse Gamer", new BigDecimal("149.90"), 5);
        service.register("Teclado Sem Fio", new BigDecimal("199.90"), 3);
        assertEquals(2, service.searchByName("TECLADO").size());
        assertEquals(1, service.searchByName(" gamer ").size());
        assertTrue(service.searchByName("monitor").isEmpty());
        assertEquals(3, service.searchByName(null).size());
    }

    @Test
    void decreaseStock_discountsEveryItemOfTheOrder() {
        Product keyboard = service.register("Teclado", new BigDecimal("299.90"), 10);
        Product mouse = service.register("Mouse", new BigDecimal("149.90"), 5);
        Order order = new Order("ORD-1", "Ana");
        order.addItem(keyboard, 3);
        order.addItem(mouse, 5);
        service.decreaseStock(order);
        assertEquals(7, keyboard.getStock());
        assertEquals(0, mouse.getStock());
    }
}
