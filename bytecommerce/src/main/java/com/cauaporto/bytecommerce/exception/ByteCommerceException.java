package com.cauaporto.bytecommerce.exception;

/** Exceção base de todas as falhas de negócio do ByteCommerce. */
public class ByteCommerceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ByteCommerceException(String message) {
        super(message);
    }

    public ByteCommerceException(String message, Throwable cause) {
        super(message, cause);
    }
}
