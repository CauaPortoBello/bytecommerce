package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;

/** Exige o nome do cliente. */
public class CustomerValidationHandler extends AbstractOrderValidationHandler {

    private static final int MIN_NAME_LENGTH = 2;

    @Override
    protected void check(Order order) {
        if (order.getCustomerName().length() < MIN_NAME_LENGTH) {
            throw reject("O nome do cliente é obrigatório (mínimo de " + MIN_NAME_LENGTH + " caracteres).");
        }
    }
}
