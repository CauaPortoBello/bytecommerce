package com.cauaporto.bytecommerce.exception;

/** Pedido reprovado por um elo da cadeia de validação. */
public class OrderValidationException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    private final String validatorName;

    public OrderValidationException(String validatorName, String message) {
        super(message);
        this.validatorName = validatorName;
    }

    /** Nome do elo da cadeia que rejeitou o pedido. */
    public String getValidatorName() {
        return validatorName;
    }
}
