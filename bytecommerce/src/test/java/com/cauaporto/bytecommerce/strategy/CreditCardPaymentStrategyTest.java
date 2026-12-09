package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.CardPaymentData;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PaymentStatus;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static com.cauaporto.bytecommerce.TestData.VALID_CARD_NUMBER;
import static com.cauaporto.bytecommerce.TestData.orderOf200;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreditCardPaymentStrategyTest {

    private final CreditCardPaymentStrategy strategy = new CreditCardPaymentStrategy(12);

    private static CardPaymentData card(String number, String limit, int installments) {
        return new CardPaymentData("ANA SOUZA", number, new BigDecimal(limit), installments);
    }

    @Test
    void pay_approvesAndSplitsIntoInstallments() {
        PaymentResult result = strategy.pay(orderOf200(), card(VALID_CARD_NUMBER, "1000", 3));

        assertEquals(PaymentStatus.APPROVED, result.status());
        assertEquals(PaymentMethod.CARTAO, result.method());
        assertEquals(new BigDecimal("0.00"), result.discount());
        assertEquals(new BigDecimal("200.00"), result.finalAmount());
        assertTrue(result.transactionCode().startsWith("CARD-"));
        assertTrue(result.message().contains("3x de 66.67"));
        assertTrue(result.message().contains("1111"));
        assertFalse(result.message().contains(VALID_CARD_NUMBER));
    }

    @Test
    void pay_refusesWhenLimitIsInsufficient() {
        PaymentResult result = strategy.pay(orderOf200(), card(VALID_CARD_NUMBER, "199.99", 1));

        assertEquals(PaymentStatus.REFUSED, result.status());
        assertTrue(result.message().contains("Limite insuficiente"));
        assertEquals(PaymentResult.NO_TRANSACTION, result.transactionCode());
    }

    @Test
    void pay_approvesWhenLimitEqualsTheTotal() {
        assertEquals(PaymentStatus.APPROVED,
                strategy.pay(orderOf200(), card(VALID_CARD_NUMBER, "200.00", 1)).status());
    }

    @Test
    void pay_acceptsNumbersWithSpacesAndHyphens() {
        assertEquals(PaymentStatus.APPROVED,
                strategy.pay(orderOf200(), card("4111 1111-1111 1111", "500", 1)).status());
    }

    @ParameterizedTest
    @ValueSource(strings = {"4111111111111112", "1234567890123456", "abcd", "4111", "", "4111 1111 1111 111X"})
    void pay_rejectsInvalidCardNumbers(String number) {
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), card(number, "1000", 1)));
    }

    @Test
    void pay_rejectsNullCardNumber() {
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), card(null, "1000", 1)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 13})
    void pay_rejectsInstallmentsOutOfRange(int installments) {
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), card(VALID_CARD_NUMBER, "1000", installments)));
    }

    @Test
    void pay_acceptsTheMaximumNumberOfInstallments() {
        assertEquals(PaymentStatus.APPROVED,
                strategy.pay(orderOf200(), card(VALID_CARD_NUMBER, "1000", 12)).status());
    }

    @Test
    void pay_rejectsInvalidHolderAndLimit() {
        Order order = orderOf200();
        assertThrows(InvalidPaymentDataException.class, () -> strategy.pay(order,
                new CardPaymentData(" ", VALID_CARD_NUMBER, new BigDecimal("1000"), 1)));
        assertThrows(InvalidPaymentDataException.class, () -> strategy.pay(order,
                new CardPaymentData(null, VALID_CARD_NUMBER, new BigDecimal("1000"), 1)));
        assertThrows(InvalidPaymentDataException.class, () -> strategy.pay(order,
                new CardPaymentData("ANA", VALID_CARD_NUMBER, null, 1)));
        assertThrows(InvalidPaymentDataException.class, () -> strategy.pay(order,
                new CardPaymentData("ANA", VALID_CARD_NUMBER, new BigDecimal("-5"), 1)));
    }

    @Test
    void pay_rejectsIncompatibleData() {
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(orderOf200(), new PixPaymentData("chave", BigDecimal.TEN)));
    }

    @Test
    void constructor_rejectsInvalidMaxInstallments() {
        assertThrows(IllegalArgumentException.class, () -> new CreditCardPaymentStrategy(0));
    }

    @Test
    void cardData_neverExposesTheFullNumber() {
        CardPaymentData data = card(VALID_CARD_NUMBER, "1000", 1);
        assertEquals("**** **** **** 1111", data.maskedNumber());
        assertFalse(data.toString().contains(VALID_CARD_NUMBER));
        assertEquals("****", card("12", "1", 1).maskedNumber());
    }
}
