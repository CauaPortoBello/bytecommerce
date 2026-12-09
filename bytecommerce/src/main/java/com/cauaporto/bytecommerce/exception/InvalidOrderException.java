package com.cauaporto.bytecommerce.exception;

/** Operação inválida sobre um pedido. */
public class InvalidOrderException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public InvalidOrderException(String message) {
        super(message);
    }
}
