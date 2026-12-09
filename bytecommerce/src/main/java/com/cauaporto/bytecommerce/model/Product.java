package com.cauaporto.bytecommerce.model;

import com.cauaporto.bytecommerce.exception.InvalidProductException;

import java.math.BigDecimal;

/** Produto do catálogo, com preço e controle simples de estoque. */
public class Product {

    private final String id;
    private final String name;
    private final BigDecimal price;
    private int stock;

    public Product(String id, String name, BigDecimal price, int stock) {
        if (id == null || id.isBlank()) {
            throw new InvalidProductException("O identificador do produto é obrigatório.");
        }
        if (name == null || name.isBlank()) {
            throw new InvalidProductException("O nome do produto é obrigatório.");
        }
        BigDecimal roundedPrice = price == null ? null : Money.round(price);
        if (roundedPrice == null || roundedPrice.signum() <= 0) {
            throw new InvalidProductException("O preço do produto deve ser maior que zero.");
        }
        if (stock < 0) {
            throw new InvalidProductException("O estoque não pode ser negativo.");
        }
        this.id = id;
        this.name = name.trim();
        this.price = roundedPrice;
        this.stock = stock;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    /** Indica se há estoque suficiente para a quantidade solicitada. */
    public boolean hasStock(int quantity) {
        return quantity > 0 && stock >= quantity;
    }

    /** Baixa a quantidade informada do estoque. */
    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new InvalidProductException("A quantidade a baixar deve ser maior que zero.");
        }
        if (quantity > stock) {
            throw new InvalidProductException("Estoque insuficiente para o produto " + name + ".");
        }
        stock -= quantity;
    }

    @Override
    public String toString() {
        return id + " - " + name + " (R$ " + price + ", estoque " + stock + ")";
    }
}
