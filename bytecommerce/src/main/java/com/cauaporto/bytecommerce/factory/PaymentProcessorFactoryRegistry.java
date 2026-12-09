package com.cauaporto.bytecommerce.factory;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.exception.UnsupportedPaymentMethodException;
import com.cauaporto.bytecommerce.model.PaymentMethod;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo de fábricas por método de pagamento. Novos métodos entram com {@link #register}, sem alterar
 * o código que consome o registro (princípio aberto/fechado).
 */
public class PaymentProcessorFactoryRegistry {

    private final Map<PaymentMethod, PaymentProcessorFactory> factories = new EnumMap<>(PaymentMethod.class);

    /** Cria o registro já com as fábricas de PIX, cartão e boleto. */
    public PaymentProcessorFactoryRegistry(AppConfig config) {
        for (PaymentProcessorFactory factory : List.of(new PixProcessorFactory(config),
                new CreditCardProcessorFactory(config), new BoletoProcessorFactory(config))) {
            factories.put(factory.getMethod(), factory);
        }
    }

    /** Registra (ou substitui) a fábrica de um método de pagamento. */
    public void register(PaymentProcessorFactory factory) {
        factories.put(factory.getMethod(), factory);
    }

    /** Retorna a fábrica do método informado. */
    public PaymentProcessorFactory forMethod(PaymentMethod method) {
        PaymentProcessorFactory factory = method == null ? null : factories.get(method);
        if (factory == null) {
            throw new UnsupportedPaymentMethodException("Método de pagamento não suportado: " + method);
        }
        return factory;
    }
}
