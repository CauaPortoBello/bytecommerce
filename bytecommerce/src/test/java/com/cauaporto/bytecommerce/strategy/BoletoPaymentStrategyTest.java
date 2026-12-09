package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.BoletoPaymentData;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PaymentStatus;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static com.cauaporto.bytecommerce.TestData.orderOf200;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoletoPaymentStrategyTest {

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-01-10T12:00:00Z"), ZoneOffset.UTC);
    private final BoletoPaymentStrategy strategy = new BoletoPaymentStrategy(3, fixedClock);

    @Test
    void pay_generatesPendingBoletoWithDueDate() {
        PaymentResult result = strategy.pay(orderOf200(), new BoletoPaymentData("123.456.789-09"));

        assertEquals(PaymentStatus.PENDING, result.status());
        assertEquals(PaymentMethod.BOLETO, result.method());
        assertEquals(new BigDecimal("200.00"), result.finalAmount());
        assertEquals(new BigDecimal("0.00"), result.discount());
        assertTrue(result.transactionCode().startsWith("BOL-"));
        assertTrue(result.message().contains("13/01/2026"));
        assertTrue(result.isPending());
    }

    @Test
    void pay_acceptsCnpjAndPlainDigits() {
        assertEquals(PaymentStatus.PENDING,
                strategy.pay(orderOf200(), new BoletoPaymentData("12.345.678/0001-95")).status());
        assertEquals(PaymentStatus.PENDING,
                strategy.pay(orderOf200(), new BoletoPaymentData("12345678909")).status());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "123", "1234567890", "123456789012", "123456789ab"})
    void pay_rejectsInvalidDocuments(String document) {
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), new BoletoPaymentData(document)));
    }

    @Test
    void pay_rejectsNullDocumentAndIncompatibleData() {
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), new BoletoPaymentData(null)));
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), new PixPaymentData("chave", BigDecimal.TEN)));
    }

    @Test
    void constructor_rejectsInvalidDueDays() {
        assertThrows(IllegalArgumentException.class, () -> new BoletoPaymentStrategy(0));
    }

    @Test
    void defaultConstructor_usesSystemClock() {
        PaymentResult result = new BoletoPaymentStrategy(1).pay(orderOf200(), new BoletoPaymentData("12345678909"));
        assertEquals(PaymentStatus.PENDING, result.status());
    }
}
