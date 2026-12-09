package com.cauaporto.bytecommerce.factory;

import com.cauaporto.bytecommerce.config.AppConfig;
import com.cauaporto.bytecommerce.exception.UnsupportedPaymentMethodException;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import com.cauaporto.bytecommerce.strategy.BoletoPaymentStrategy;
import com.cauaporto.bytecommerce.strategy.CreditCardPaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PaymentStrategy;
import com.cauaporto.bytecommerce.strategy.PixPaymentStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;

import static com.cauaporto.bytecommerce.TestData.orderOf200;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentProcessorFactoryTest {

    private PaymentProcessorFactoryRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new PaymentProcessorFactoryRegistry(AppConfig.getInstance());
    }

    @ParameterizedTest
    @EnumSource(PaymentMethod.class)
    void registry_hasAFactoryForEveryPaymentMethod(PaymentMethod method) {
        PaymentProcessorFactory factory = registry.forMethod(method);
        assertEquals(method, factory.getMethod());
        assertEquals(method, factory.createProcessor().getMethod());
    }

    @Test
    void eachFactory_createsTheMatchingConcreteStrategy() {
        assertInstanceOf(PixPaymentStrategy.class, registry.forMethod(PaymentMethod.PIX).createProcessor());
        assertInstanceOf(CreditCardPaymentStrategy.class, registry.forMethod(PaymentMethod.CARTAO).createProcessor());
        assertInstanceOf(BoletoPaymentStrategy.class, registry.forMethod(PaymentMethod.BOLETO).createProcessor());
    }

    @Test
    void createProcessor_returnsANewInstanceOnEachCall() {
        PaymentProcessorFactory factory = registry.forMethod(PaymentMethod.PIX);
        assertNotSame(factory.createProcessor(), factory.createProcessor());
    }

    @Test
    void factories_useTheValuesFromAppConfig() {
        PaymentResult result = registry.forMethod(PaymentMethod.PIX)
                .processPayment(orderOf200(), new PixPaymentData("chave", new BigDecimal("500")));
        BigDecimal expectedDiscount = new BigDecimal("200.00")
                .multiply(AppConfig.getInstance().getPixDiscountPercent())
                .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
        assertEquals(expectedDiscount, result.discount());
    }

    @Test
    void forMethod_rejectsNull() {
        assertThrows(UnsupportedPaymentMethodException.class, () -> registry.forMethod(null));
    }

    @Test
    void register_allowsNewMethodsWithoutChangingTheConsumers() {
        PaymentStrategy fixedStrategy = new PaymentStrategy() {
            @Override
            public PaymentMethod getMethod() {
                return PaymentMethod.PIX;
            }

            @Override
            public PaymentResult pay(Order order, PaymentData data) {
                return PaymentResult.approved(order, PaymentMethod.PIX, BigDecimal.ZERO, "STUB-1", "estratégia de teste");
            }
        };
        PaymentProcessorFactory customFactory = new PaymentProcessorFactory() {
            @Override
            public PaymentMethod getMethod() {
                return PaymentMethod.PIX;
            }

            @Override
            public PaymentStrategy createProcessor() {
                return fixedStrategy;
            }
        };

        registry.register(customFactory);

        assertSame(customFactory, registry.forMethod(PaymentMethod.PIX));
        PaymentResult result = registry.forMethod(PaymentMethod.PIX)
                .processPayment(orderOf200(), new PixPaymentData("chave", BigDecimal.ZERO));
        assertEquals("STUB-1", result.transactionCode());
    }
}
