package com.cauaporto.bytecommerce.model;

import java.math.BigDecimal;

/**
 * Dados de um pagamento com cartão de crédito simulado.
 *
 * @param holderName     nome impresso no cartão
 * @param cardNumber     número do cartão (13 a 19 dígitos)
 * @param availableLimit limite simulado disponível no cartão
 * @param installments   número de parcelas
 */
public record CardPaymentData(String holderName, String cardNumber, BigDecimal availableLimit, int installments)
        implements PaymentData {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.CARTAO;
    }

    /** Número mascarado, exibindo apenas os quatro últimos dígitos. */
    public String maskedNumber() {
        String digits = cardNumber == null ? "" : cardNumber.replaceAll("\\D", "");
        if (digits.length() < 4) {
            return "****";
        }
        return "**** **** **** " + digits.substring(digits.length() - 4);
    }

    /** Evita expor o número completo do cartão em logs e mensagens. */
    @Override
    public String toString() {
        return "CardPaymentData[holderName=" + holderName + ", cardNumber=" + maskedNumber()
                + ", availableLimit=" + availableLimit + ", installments=" + installments + "]";
    }
}
