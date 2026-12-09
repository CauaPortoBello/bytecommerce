package com.cauaporto.bytecommerce.exception;

/** Método de pagamento sem processador registrado. */
public class UnsupportedPaymentMethodException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public UnsupportedPaymentMethodException(String message) {
        super(message);
    }
}
