package com.cauaporto.bytecommerce.service;

import com.cauaporto.bytecommerce.exception.OrderNotFoundException;
import com.cauaporto.bytecommerce.model.Order;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Criação e consulta de pedidos (armazenamento em memória). */
public class OrderService {

    private final ProductService productService;
    private final Map<String, Order> orders = new LinkedHashMap<>();
    private int sequence;

    public OrderService(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Cria um pedido com múltiplos produtos.
     *
     * @param itemsByProductId quantidade desejada por identificador de produto (pode ser nulo ou vazio)
     * @throws com.cauaporto.bytecommerce.exception.ProductNotFoundException se algum produto não existir
     * @throws com.cauaporto.bytecommerce.exception.InvalidOrderException    se alguma quantidade for inválida
     */
    public Order createOrder(String customerName, Map<String, Integer> itemsByProductId) {
        Order order = new Order(String.format("ORD-%04d", sequence + 1), customerName);
        if (itemsByProductId != null) {
            for (Map.Entry<String, Integer> entry : itemsByProductId.entrySet()) {
                Integer quantity = entry.getValue();
                order.addItem(productService.findById(entry.getKey()), quantity == null ? 0 : quantity);
            }
        }
        sequence++;
        orders.put(order.getId(), order);
        return order;
    }

    /** Adiciona um produto a um pedido ainda aberto. */
    public Order addItem(String orderId, String productId, int quantity) {
        Order order = findById(orderId);
        order.addItem(productService.findById(productId), quantity);
        return order;
    }

    public Order findById(String orderId) {
        Order order = orderId == null ? null : orders.get(orderId);
        if (order == null) {
            throw new OrderNotFoundException(orderId);
        }
        return order;
    }

    public List<Order> listAll() {
        return Collections.unmodifiableList(new ArrayList<>(orders.values()));
    }
}
