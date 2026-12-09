package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.model.Order;

/**
 * Padrão <b>Chain of Responsibility</b>: cada elo valida um aspecto do pedido e, se aprovar,
 * repassa o pedido ao próximo elo da cadeia.
 */
public interface OrderValidationHandler {

    /**
     * Define o próximo elo da cadeia.
     *
     * @return o próprio {@code next}, permitindo encadear chamadas de forma fluente
     */
    OrderValidationHandler setNext(OrderValidationHandler next);

    /**
     * Valida o pedido neste elo e nos seguintes.
     *
     * @throws com.cauaporto.bytecommerce.exception.OrderValidationException no primeiro elo que reprovar
     */
    void validate(Order order);
}
