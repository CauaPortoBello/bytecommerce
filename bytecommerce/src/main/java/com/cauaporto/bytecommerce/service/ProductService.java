package com.cauaporto.bytecommerce.service;

import com.cauaporto.bytecommerce.exception.ProductNotFoundException;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderItem;
import com.cauaporto.bytecommerce.model.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Cadastro e consulta de produtos (armazenamento em memória). */
public class ProductService {

    private final Map<String, Product> products = new LinkedHashMap<>();
    private int sequence;

    /** Cadastra um produto e retorna-o com o identificador gerado (PROD-001, PROD-002, ...). */
    public Product register(String name, BigDecimal price, int stock) {
        String id = String.format("PROD-%03d", sequence + 1);
        Product product = new Product(id, name, price, stock);
        sequence++;
        products.put(id, product);
        return product;
    }

    public Product findById(String id) {
        Product product = id == null ? null : products.get(id);
        if (product == null) {
            throw new ProductNotFoundException(id);
        }
        return product;
    }

    public List<Product> listAll() {
        return Collections.unmodifiableList(new ArrayList<>(products.values()));
    }

    /** Busca produtos cujo nome contém o texto informado, sem diferenciar maiúsculas de minúsculas. */
    public List<Product> searchByName(String term) {
        String normalized = term == null ? "" : term.trim().toLowerCase(Locale.ROOT);
        List<Product> found = new ArrayList<>();
        for (Product product : products.values()) {
            if (product.getName().toLowerCase(Locale.ROOT).contains(normalized)) {
                found.add(product);
            }
        }
        return Collections.unmodifiableList(found);
    }

    /** Baixa do estoque todos os itens do pedido. */
    public void decreaseStock(Order order) {
        for (OrderItem item : order.getItems()) {
            findById(item.getProduct().getId()).decreaseStock(item.getQuantity());
        }
    }
}
