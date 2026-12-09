package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;

import java.math.BigDecimal;

/** Exige um valor mínimo para o pedido. */
public class MinimumValueValidationHandler extends AbstractOrderValidationHandler {

    private final BigDecimal minimumValue;

    public MinimumValueValidationHandler(BigDecimal minimumValue) {
        this.minimumValue = minimumValue;
    }

    @Override
    protected void check(Order order) {
        if (order.getTotal().compareTo(minimumValue) < 0) {
            throw reject("O valor do pedido (" + order.getTotal().toPlainString()
                    + ") é inferior ao mínimo de " + minimumValue.toPlainString() + ".");
        }
    }
}
