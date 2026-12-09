package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.OrderItem;

/** Confere se há estoque para todos os itens do pedido. */
public class StockValidationHandler extends AbstractOrderValidationHandler {

    @Override
    protected void check(Order order) {
        for (OrderItem item : order.getItems()) {
            if (!item.getProduct().hasStock(item.getQuantity())) {
                throw reject("Estoque insuficiente para " + item.getProduct().getName() + ": solicitado "
                        + item.getQuantity() + ", disponível " + item.getProduct().getStock() + ".");
            }
        }
    }
}
