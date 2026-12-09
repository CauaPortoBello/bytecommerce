package com.cauaporto.bytecommerce.model;

import com.cauaporto.bytecommerce.exception.InvalidProductException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductTest {

    @Test
    void constructor_storesDataAndRoundsPrice() {
        Product product = new Product("P-1", "  Caneca  ", new BigDecimal("19.999"), 4);
        assertEquals("P-1", product.getId());
        assertEquals("Caneca", product.getName());
        assertEquals(new BigDecimal("20.00"), product.getPrice());
        assertEquals(4, product.getStock());
    }

    @Test
    void constructor_rejectsInvalidData() {
        BigDecimal price = new BigDecimal("10.00");
        assertThrows(InvalidProductException.class, () -> new Product("", "Nome", price, 1));
        assertThrows(InvalidProductException.class, () -> new Product(null, "Nome", price, 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", " ", price, 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", null, price, 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", "Nome", null, 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", "Nome", BigDecimal.ZERO, 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", "Nome", new BigDecimal("-1"), 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", "Nome", new BigDecimal("0.004"), 1));
        assertThrows(InvalidProductException.class, () -> new Product("P-1", "Nome", price, -1));
    }

    @Test
    void hasStock_comparesQuantityWithStock() {
        Product product = new Product("P-1", "Nome", new BigDecimal("10"), 5);
        assertTrue(product.hasStock(5));
        assertFalse(product.hasStock(6));
        assertFalse(product.hasStock(0));
    }

    @Test
    void decreaseStock_updatesStockAndRejectsInvalidAmounts() {
        Product product = new Product("P-1", "Nome", new BigDecimal("10"), 5);
        product.decreaseStock(2);
        assertEquals(3, product.getStock());
        assertThrows(InvalidProductException.class, () -> product.decreaseStock(4));
        assertThrows(InvalidProductException.class, () -> product.decreaseStock(0));
        assertEquals(3, product.getStock());
    }
}
