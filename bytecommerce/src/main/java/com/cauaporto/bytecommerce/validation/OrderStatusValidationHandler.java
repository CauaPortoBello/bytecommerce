package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;

/** Só permite finalizar pedidos novos ou com pagamento recusado. */
public class OrderStatusValidationHandler extends AbstractOrderValidationHandler {

    @Override
    protected void check(Order order) {
        if (!order.isOpenForCheckout()) {
            throw reject("O pedido " + order.getId() + " não pode ser finalizado (status: "
                    + order.getStatus().getDescription() + ").");
        }
    }
}
