package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;

import java.util.UUID;

/**
 * Base das estratégias: centraliza as verificações comuns (pedido, valor e tipo de dado)
 * e delega a regra específica de cada método para {@link #process(Order, PaymentData)}.
 */
public abstract class AbstractPaymentStrategy<T extends PaymentData> implements PaymentStrategy {

    private final PaymentMethod method;
    private final Class<T> dataType;

    protected AbstractPaymentStrategy(PaymentMethod method, Class<T> dataType) {
        this.method = method;
        this.dataType = dataType;
    }

    @Override
    public PaymentMethod getMethod() {
        return method;
    }

    @Override
    public final PaymentResult pay(Order order, PaymentData data) {
        if (order == null) {
            throw new InvalidPaymentDataException("O pedido a ser pago não foi informado.");
        }
        if (order.getTotal().signum() <= 0) {
            throw new InvalidPaymentDataException("O pedido não possui valor a pagar.");
        }
        if (!dataType.isInstance(data)) {
            throw new InvalidPaymentDataException("Dados de pagamento ausentes ou incompatíveis com "
                    + method.getDisplayName() + ".");
        }
        return process(order, dataType.cast(data));
    }

    /** Regra específica do método de pagamento, já com o tipo de dado correto. */
    protected abstract PaymentResult process(Order order, T data);

    /** Gera um código de transação simulado, por exemplo {@code PIX-3F9A12BC}. */
    protected static String newTransactionCode(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
