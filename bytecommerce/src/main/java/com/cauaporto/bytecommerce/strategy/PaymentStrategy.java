package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;

/**
 * Padrão <b>Strategy</b>: contrato comum das estratégias de pagamento.
 * Cada implementação encapsula as regras de um método (PIX, cartão ou boleto).
 */
public interface PaymentStrategy {

    /** Método de pagamento atendido por esta estratégia. */
    PaymentMethod getMethod();

    /**
     * Processa o pagamento (simulação didática, sem integração financeira real).
     *
     * @throws com.cauaporto.bytecommerce.exception.InvalidPaymentDataException se os dados forem inválidos
     */
    PaymentResult pay(Order order, PaymentData data);
}
