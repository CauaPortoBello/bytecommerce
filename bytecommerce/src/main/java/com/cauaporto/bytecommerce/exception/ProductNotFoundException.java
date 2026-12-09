package com.cauaporto.bytecommerce.exception;

/** Produto não encontrado no cadastro. */
public class ProductNotFoundException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public ProductNotFoundException(String productId) {
        super("Produto não encontrado: " + productId);
    }
}
