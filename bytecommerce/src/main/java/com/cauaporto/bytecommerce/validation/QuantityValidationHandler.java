package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderItem;

/** Limita a quantidade de produtos distintos e a quantidade por item. */
public class QuantityValidationHandler extends AbstractOrderValidationHandler {

    private final int maxDistinctItems;
    private final int maxQuantityPerItem;

    public QuantityValidationHandler(int maxDistinctItems, int maxQuantityPerItem) {
        this.maxDistinctItems = maxDistinctItems;
        this.maxQuantityPerItem = maxQuantityPerItem;
    }

    @Override
    protected void check(Order order) {
        if (order.getItems().size() > maxDistinctItems) {
            throw reject("O pedido excede o limite de " + maxDistinctItems + " produtos distintos.");
        }
        for (OrderItem item : order.getItems()) {
            if (item.getQuantity() > maxQuantityPerItem) {
                throw reject("Quantidade acima do limite de " + maxQuantityPerItem + " unidades para o produto "
                        + item.getProduct().getName() + ".");
            }
        }
    }
}
