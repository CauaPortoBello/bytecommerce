package com.cauaporto.bytecommerce.model;

import com.cauaporto.bytecommerce.exception.InvalidOrderException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pedido com múltiplos itens, cálculo automático do total e controle de status. */
public class Order {

    private final String id;
    private final String customerName;
    private final Map<String, OrderItem> items = new LinkedHashMap<>();
    private final LocalDateTime createdAt = LocalDateTime.now();
    private OrderStatus status = OrderStatus.CREATED;

    public Order(String id, String customerName) {
        if (id == null || id.isBlank()) {
            throw new InvalidOrderException("O identificador do pedido é obrigatório.");
        }
        this.id = id;
        this.customerName = customerName == null ? "" : customerName.trim();
    }

    public String getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** Lista imutável dos itens, na ordem em que foram adicionados. */
    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(items.values()));
    }

    /** Adiciona um produto; se já existir no pedido, as quantidades são somadas. */
    public void addItem(Product product, int quantity) {
        requireOpen();
        OrderItem newItem = new OrderItem(product, quantity);
        items.merge(product.getId(), newItem, OrderItem::combine);
    }

    /** Valor total do pedido (soma dos subtotais dos itens). */
    public BigDecimal getTotal() {
        return items.values().stream()
                .map(OrderItem::getSubtotal)
                .reduce(Money.ZERO, BigDecimal::add);
    }

    public boolean isOpenForCheckout() {
        return status.isOpenForCheckout();
    }

    public void markPaid() {
        transitionTo(OrderStatus.PAID);
    }

    public void markAwaitingPayment() {
        transitionTo(OrderStatus.AWAITING_PAYMENT);
    }

    public void markPaymentRefused() {
        transitionTo(OrderStatus.PAYMENT_REFUSED);
    }

    private void transitionTo(OrderStatus newStatus) {
        requireOpen();
        this.status = newStatus;
    }

    private void requireOpen() {
        if (!status.isOpenForCheckout()) {
            throw new InvalidOrderException("O pedido " + id + " não pode mais ser alterado (status: "
                    + status.getDescription() + ").");
        }
    }
}
