package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.CardPaymentData;
import com.cauaporto.bytecommerce.model.Money;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cartão de crédito simulado: valida o número (Luhn), as parcelas e o limite disponível. */
public class CreditCardPaymentStrategy extends AbstractPaymentStrategy<CardPaymentData> {

    private final int maxInstallments;

    public CreditCardPaymentStrategy(int maxInstallments) {
        super(PaymentMethod.CARTAO, CardPaymentData.class);
        if (maxInstallments < 1) {
            throw new IllegalArgumentException("O máximo de parcelas deve ser pelo menos 1.");
        }
        this.maxInstallments = maxInstallments;
    }

    @Override
    protected PaymentResult process(Order order, CardPaymentData data) {
        if (data.holderName() == null || data.holderName().isBlank()) {
            throw new InvalidPaymentDataException("O nome do titular do cartão é obrigatório.");
        }
        String digits = data.cardNumber() == null ? "" : data.cardNumber().replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}") || !passesLuhn(digits)) {
            throw new InvalidPaymentDataException("Número de cartão inválido.");
        }
        if (data.installments() < 1 || data.installments() > maxInstallments) {
            throw new InvalidPaymentDataException("O número de parcelas deve estar entre 1 e "
                    + maxInstallments + ".");
        }
        if (data.availableLimit() == null || data.availableLimit().signum() < 0) {
            throw new InvalidPaymentDataException("O limite informado para o cartão é inválido.");
        }

        BigDecimal total = order.getTotal();
        if (data.availableLimit().compareTo(total) < 0) {
            return PaymentResult.refused(order, getMethod(), Money.ZERO, "Limite insuficiente: valor a pagar "
                    + total.toPlainString() + ", limite disponível "
                    + Money.round(data.availableLimit()).toPlainString() + ".");
        }
        BigDecimal installmentValue = total.divide(BigDecimal.valueOf(data.installments()), Money.SCALE,
                RoundingMode.HALF_UP);
        return PaymentResult.approved(order, getMethod(), Money.ZERO, newTransactionCode("CARD"),
                "Pagamento aprovado no cartão " + data.maskedNumber() + " em " + data.installments()
                        + "x de " + installmentValue.toPlainString() + ".");
    }

    /** Algoritmo de Luhn, usado para detectar números de cartão digitados incorretamente. */
    private static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int digit = digits.charAt(i) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
