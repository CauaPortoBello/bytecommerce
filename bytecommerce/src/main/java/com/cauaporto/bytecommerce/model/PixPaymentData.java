package com.cauaporto.bytecommerce.model;

import java.math.BigDecimal;

/**
 * Dados de um pagamento PIX simulado.
 *
 * @param pixKey           chave PIX do pagador
 * @param availableBalance saldo simulado da conta do pagador
 */
public record PixPaymentData(String pixKey, BigDecimal availableBalance) implements PaymentData {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.PIX;
    }
}
