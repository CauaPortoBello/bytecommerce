package com.cauaporto.bytecommerce.factory;

import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.strategy.PaymentStrategy;

/**
 * Padrão <b>Factory Method</b>: o criador abstrato declara {@link #createProcessor()} e as subclasses
 * decidem qual {@link PaymentStrategy} concreta instanciar. A operação {@link #processPayment} usa o
 * produto sem conhecer a sua classe concreta.
 */
public abstract class PaymentProcessorFactory {

    /** Método de pagamento atendido por esta fábrica. */
    public abstract PaymentMethod getMethod();

    /** Factory Method: cria a estratégia de pagamento correspondente. */
    public abstract PaymentStrategy createProcessor();

    /** Cria o processador e executa o pagamento. */
    public final PaymentResult processPayment(Order order, PaymentData data) {
        return createProcessor().pay(order, data);
    }
}
