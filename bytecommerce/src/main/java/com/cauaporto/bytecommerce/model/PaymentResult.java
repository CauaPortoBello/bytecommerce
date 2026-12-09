package com.cauaporto.bytecommerce.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Resultado imutável do processamento de um pagamento.
 *
 * @param orderId         pedido pago
 * @param method          método utilizado
 * @param status          aprovado, pendente ou recusado
 * @param originalAmount  total do pedido
 * @param discount        desconto aplicado (ex.: PIX)
 * @param finalAmount     valor a pagar após o desconto
 * @param transactionCode código simulado da transação ({@link #NO_TRANSACTION} quando recusado)
 * @param message         descrição legível do resultado
 * @param processedAt     momento do processamento
 */
public record PaymentResult(String orderId, PaymentMethod method, PaymentStatus status,
                            BigDecimal originalAmount, BigDecimal discount, BigDecimal finalAmount,
                            String transactionCode, String message, LocalDateTime processedAt) {

    public static final String NO_TRANSACTION = "N/A";

    public static PaymentResult approved(Order order, PaymentMethod method, BigDecimal discount,
                                         String transactionCode, String message) {
        return build(order, method, PaymentStatus.APPROVED, discount, transactionCode, message);
    }

    public static PaymentResult pending(Order order, PaymentMethod method, BigDecimal discount,
                                        String transactionCode, String message) {
        return build(order, method, PaymentStatus.PENDING, discount, transactionCode, message);
    }

    public static PaymentResult refused(Order order, PaymentMethod method, BigDecimal discount, String message) {
        return build(order, method, PaymentStatus.REFUSED, discount, NO_TRANSACTION, message);
    }

    public boolean isApproved() {
        return status == PaymentStatus.APPROVED;
    }

    public boolean isPending() {
        return status == PaymentStatus.PENDING;
    }

    public boolean isRefused() {
        return status == PaymentStatus.REFUSED;
    }

    private static PaymentResult build(Order order, PaymentMethod method, PaymentStatus status,
                                       BigDecimal discount, String transactionCode, String message) {
        BigDecimal total = order.getTotal();
        BigDecimal roundedDiscount = Money.round(discount);
        return new PaymentResult(order.getId(), method, status, total, roundedDiscount,
                Money.round(total.subtract(roundedDiscount)), transactionCode, message, LocalDateTime.now());
    }
}
