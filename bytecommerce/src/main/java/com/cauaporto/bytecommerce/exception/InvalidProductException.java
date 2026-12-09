package com.cauaporto.bytecommerce.exception;

/** Dados de produto inválidos. */
public class InvalidProductException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public InvalidProductException(String message) {
        super(message);
    }
}
