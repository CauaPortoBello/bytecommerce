package com.cauaporto.bytecommerce.model;

/**
 * Dados de um boleto simulado.
 *
 * @param payerDocument CPF (11 dígitos) ou CNPJ (14 dígitos) do pagador
 */
public record BoletoPaymentData(String payerDocument) implements PaymentData {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.BOLETO;
    }
}
