package com.cauaporto.bytecommerce.factory;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.strategy.BoletoPaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PaymentStrategy;

/** Cria processadores de boleto configurados com o prazo de vencimento de {@link AppConfig}. */
public class BoletoProcessorFactory extends PaymentProcessorFactory {

    private final AppConfig config;

    public BoletoProcessorFactory(AppConfig config) {
        this.config = config;
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.BOLETO;
    }

    @Override
    public PaymentStrategy createProcessor() {
        return new BoletoPaymentStrategy(config.getBoletoDueDays());
    }
}
