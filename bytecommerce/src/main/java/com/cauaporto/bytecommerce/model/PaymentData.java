package com.cauaporto.bytecommerce.model;

/**
 * Dados informados pelo cliente para pagar um pedido. Cada método de pagamento possui o seu tipo de dado.
 */
public sealed interface PaymentData permits PixPaymentData, CardPaymentData, BoletoPaymentData {

    /** Método de pagamento ao qual os dados se destinam. */
    PaymentMethod method();
}
