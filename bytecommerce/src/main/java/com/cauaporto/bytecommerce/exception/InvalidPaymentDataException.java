package com.cauaporto.bytecommerce.exception;

/** Dados de pagamento ausentes, malformados ou incompatíveis com o método. */
public class InvalidPaymentDataException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public InvalidPaymentDataException(String message) {
        super(message);
    }
}
