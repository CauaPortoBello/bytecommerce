package com.cauaporto.bytecommerce;

import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.Product;

import java.math.BigDecimal;

/** Fábricas de objetos compartilhadas pelos testes. */
public final class TestData {

    /** Número de cartão de teste público, válido no algoritmo de Luhn. */
    public static final String VALID_CARD_NUMBER = "4111111111111111";

    private TestData() {
    }

    public static Product product(String id, String name, String price, int stock) {
        return new Product(id, name, new BigDecimal(price), stock);
    }

    public static Order order(String customer, Product product, int quantity) {
        Order order = new Order("ORD-TEST", customer);
        order.addItem(product, quantity);
        return order;
    }

    /** Pedido de R$ 200,00 (2 x R$ 100,00). */
    public static Order orderOf200() {
        return order("Cliente Teste", product("P-1", "Produto Cem", "100.00", 10), 2);
    }
}
