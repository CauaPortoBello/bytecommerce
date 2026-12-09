package com.cauaporto.bytecommerce.model;

import com.cauaporto.bytecommerce.exception.InvalidOrderException;

import java.math.BigDecimal;

/** Item imutável de um pedido: produto e quantidade. */
public final class OrderItem {

    private final Product product;
    private final int quantity;

    public OrderItem(Product product, int quantity) {
        if (product == null) {
            throw new InvalidOrderException("O produto do item é obrigatório.");
        }
        if (quantity <= 0) {
            throw new InvalidOrderException("A quantidade do item deve ser maior que zero.");
        }
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    /** Preço unitário multiplicado pela quantidade. */
    public BigDecimal getSubtotal() {
        return Money.round(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
    }

    /** Soma as quantidades de dois itens do mesmo produto, gerando um novo item. */
    OrderItem combine(OrderItem other) {
        return new OrderItem(product, quantity + other.quantity);
    }
}
