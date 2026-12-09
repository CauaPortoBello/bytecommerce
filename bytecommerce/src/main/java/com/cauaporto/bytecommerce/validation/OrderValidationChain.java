package com.cauaporto.bytecommerce.validation;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.model.Order;

import java.util.Objects;

/** Monta e executa a cadeia de validação de pedidos. */
public class OrderValidationChain {

    private final OrderValidationHandler first;

    public OrderValidationChain(OrderValidationHandler first) {
        this.first = Objects.requireNonNull(first, "O primeiro elo da cadeia é obrigatório.");
    }

    /**
     * Cadeia padrão: status, cliente, itens, quantidades, estoque e valor mínimo,
     * parametrizada por {@link AppConfig}.
     */
    public static OrderValidationChain createDefault(AppConfig config) {
        OrderValidationHandler status = new OrderStatusValidationHandler();
        status.setNext(new CustomerValidationHandler())
                .setNext(new EmptyOrderValidationHandler())
                .setNext(new QuantityValidationHandler(config.getMaxDistinctItemsPerOrder(),
                        config.getMaxQuantityPerItem()))
                .setNext(new StockValidationHandler())
                .setNext(new MinimumValueValidationHandler(config.getMinimumOrderValue()));
        return new OrderValidationChain(status);
    }

    /** Valida o pedido; lança {@code OrderValidationException} no primeiro elo que reprovar. */
    public void validate(Order order) {
        first.validate(Objects.requireNonNull(order, "O pedido é obrigatório."));
    }
}
