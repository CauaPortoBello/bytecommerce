package com.cauaporto.bytecommerce.factory;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.strategy.CreditCardPaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PaymentStrategy;

/** Cria processadores de cartão de crédito configurados com o máximo de parcelas de {@link AppConfig}. */
public class CreditCardProcessorFactory extends PaymentProcessorFactory {

    private final AppConfig config;

    public CreditCardProcessorFactory(AppConfig config) {
        this.config = config;
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.CARTAO;
    }

    @Override
    public PaymentStrategy createProcessor() {
        return new CreditCardPaymentStrategy(config.getMaxCardInstallments());
    }
}
