package com.cauaporto.bytecommerce.factory;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.strategy.PaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PixPaymentStrategy;

/** Cria processadores PIX configurados com o desconto definido em {@link AppConfig}. */
public class PixProcessorFactory extends PaymentProcessorFactory {

    private final AppConfig config;

    public PixProcessorFactory(AppConfig config) {
        this.config = config;
    }

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.PIX;
    }

    @Override
    public PaymentStrategy createProcessor() {
        return new PixPaymentStrategy(config.getPixDiscountPercent());
    }
}
