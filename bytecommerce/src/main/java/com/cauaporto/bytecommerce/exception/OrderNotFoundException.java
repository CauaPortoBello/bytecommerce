package com.cauaporto.bytecommerce.exception;

/** Pedido não encontrado. */
public class OrderNotFoundException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public OrderNotFoundException(String orderId) {
        super("Pedido não encontrado: " + orderId);
    }
}
