package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;

/** Rejeita pedidos sem itens. */
public class EmptyOrderValidationHandler extends AbstractOrderValidationHandler {

    @Override
    protected void check(Order order) {
        if (order.getItems().isEmpty()) {
            throw reject("O pedido não possui itens.");
        }
    }
}
