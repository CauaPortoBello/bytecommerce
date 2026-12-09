package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.exception.OrderValidationException;
import com.cauaporto.bytecommerce.model.Order;

/** Base dos elos: executa a própria verificação e, se aprovada, repassa o pedido ao próximo elo. */
public abstract class AbstractOrderValidationHandler implements OrderValidationHandler {

    private OrderValidationHandler next;

    @Override
    public final OrderValidationHandler setNext(OrderValidationHandler next) {
        this.next = next;
        return next;
    }

    @Override
    public final void validate(Order order) {
        check(order);
        if (next != null) {
            next.validate(order);
        }
    }

    /** Regra específica do elo; deve lançar {@link #reject(String)} quando o pedido for inválido. */
    protected abstract void check(Order order);

    protected OrderValidationException reject(String message) {
        return new OrderValidationException(getClass().getSimpleName(), message);
    }
}
