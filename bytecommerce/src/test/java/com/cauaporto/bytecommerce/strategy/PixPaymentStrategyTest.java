package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.BoletoPaymentData;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;
import com.cauaporto.bytecommerce.model.PaymentStatus;
import com.cauaporto.bytecommerce.model.PixPaymentData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.cauaporto.bytecommerce.TestData.order;
import static com.cauaporto.bytecommerce.TestData.orderOf200;
import static com.cauaporto.bytecommerce.TestData.product;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PixPaymentStrategyTest {

    private final PixPaymentStrategy strategy = new PixPaymentStrategy(new BigDecimal("5"));

    @Test
    void pay_approvesWithDiscountWhenBalanceIsEnough() {
        PaymentResult result = strategy.pay(orderOf200(), new PixPaymentData("ana@email.com", new BigDecimal("500")));

        assertEquals(PaymentStatus.APPROVED, result.status());
        assertEquals(PaymentMethod.PIX, result.method());
        assertEquals(new BigDecimal("200.00"), result.originalAmount());
        assertEquals(new BigDecimal("10.00"), result.discount());
        assertEquals(new BigDecimal("190.00"), result.finalAmount());
        assertTrue(result.transactionCode().startsWith("PIX-"));
        assertTrue(result.isApproved());
    }

    @Test
    void pay_roundsDiscountHalfUp() {
        Order order = order("Ana", product("P-1", "Item", "599.70", 5), 1);
        PaymentResult result = strategy.pay(order, new PixPaymentData("chave", new BigDecimal("1000")));
        assertEquals(new BigDecimal("29.99"), result.discount());
        assertEquals(new BigDecimal("569.71"), result.finalAmount());
    }

    @Test
    void pay_withZeroDiscountChargesTheFullAmount() {
        PaymentResult result = new PixPaymentStrategy(BigDecimal.ZERO)
                .pay(orderOf200(), new PixPaymentData("chave", new BigDecimal("200")));
        assertEquals(new BigDecimal("0.00"), result.discount());
        assertEquals(new BigDecimal("200.00"), result.finalAmount());
    }

    @Test
    void pay_refusesWhenBalanceIsInsufficient() {
        PaymentResult result = strategy.pay(orderOf200(), new PixPaymentData("chave", new BigDecimal("100")));

        assertEquals(PaymentStatus.REFUSED, result.status());
        assertTrue(result.isRefused());
        assertTrue(result.message().contains("Saldo insuficiente"));
        assertEquals(PaymentResult.NO_TRANSACTION, result.transactionCode());
    }

    @Test
    void pay_approvesWhenBalanceEqualsTheAmountToPay() {
        PaymentResult result = strategy.pay(orderOf200(), new PixPaymentData("chave", new BigDecimal("190.00")));
        assertEquals(PaymentStatus.APPROVED, result.status());
    }

    @Test
    void pay_rejectsInvalidPixData() {
        Order order = orderOf200();
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(order, new PixPaymentData(" ", new BigDecimal("500"))));
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(order, new PixPaymentData(null, new BigDecimal("500"))));
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(order, new PixPaymentData("chave", null)));
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(order, new PixPaymentData("chave", new BigDecimal("-1"))));
    }

    @Test
    void pay_rejectsMissingOrIncompatibleArguments() {
        Order order = orderOf200();
        assertThrows(InvalidPaymentDataException.class, () -> strategy.pay(order, null));
        assertThrows(InvalidPaymentDataException.class, () -> strategy.pay(order, new BoletoPaymentData("12345678909")));
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(null, new PixPaymentData("chave", BigDecimal.TEN)));
        assertThrows(InvalidPaymentDataException.class,
                () -> strategy.pay(new Order("ORD-E", "Ana"), new PixPaymentData("chave", BigDecimal.TEN)));
    }

    @Test
    void constructor_rejectsInvalidDiscount() {
        assertThrows(IllegalArgumentException.class, () -> new PixPaymentStrategy(null));
        assertThrows(IllegalArgumentException.class, () -> new PixPaymentStrategy(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> new PixPaymentStrategy(new BigDecimal("100.01")));
    }

    @Test
    void getMethod_isPix() {
        assertEquals(PaymentMethod.PIX, strategy.getMethod());
    }
}
