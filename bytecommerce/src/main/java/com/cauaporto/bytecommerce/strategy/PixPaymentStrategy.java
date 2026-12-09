package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.Money;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PixPaymentData;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** PIX simulado: aprovação imediata com desconto percentual, desde que haja saldo. */
public class PixPaymentStrategy extends AbstractPaymentStrategy<PixPaymentData> {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal discountPercent;

    public PixPaymentStrategy(BigDecimal discountPercent) {
        super(PaymentMethod.PIX, PixPaymentData.class);
        if (discountPercent == null || discountPercent.signum() < 0 || discountPercent.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("O desconto PIX deve estar entre 0 e 100.");
        }
        this.discountPercent = discountPercent;
    }

    @Override
    protected PaymentResult process(Order order, PixPaymentData data) {
        if (data.pixKey() == null || data.pixKey().isBlank()) {
            throw new InvalidPaymentDataException("A chave PIX é obrigatória.");
        }
        if (data.availableBalance() == null || data.availableBalance().signum() < 0) {
            throw new InvalidPaymentDataException("O saldo informado para o PIX é inválido.");
        }

        BigDecimal total = order.getTotal();
        BigDecimal discount = Money.round(total.multiply(discountPercent).divide(HUNDRED, Money.SCALE,
                RoundingMode.HALF_UP));
        BigDecimal amountToPay = Money.round(total.subtract(discount));

        if (data.availableBalance().compareTo(amountToPay) < 0) {
            return PaymentResult.refused(order, getMethod(), discount, "Saldo insuficiente: valor a pagar "
                    + amountToPay.toPlainString() + ", saldo disponível "
                    + Money.round(data.availableBalance()).toPlainString() + ".");
        }
        return PaymentResult.approved(order, getMethod(), discount, newTransactionCode("PIX"),
                "Pagamento PIX aprovado com " + discountPercent.stripTrailingZeros().toPlainString()
                        + "% de desconto.");
    }
}
