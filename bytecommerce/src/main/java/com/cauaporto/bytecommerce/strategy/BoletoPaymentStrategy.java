package com.cauaporto.bytecommerce.strategy;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.model.BoletoPaymentData;
import com.cauaporto.bytecommerce.model.Money;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentMethod;
import com.cauaporto.bytecommerce.model.PaymentResult;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Boleto simulado: gera o boleto com vencimento e deixa o pagamento pendente de compensação. */
public class BoletoPaymentStrategy extends AbstractPaymentStrategy<BoletoPaymentData> {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final int dueDays;
    private final Clock clock;

    public BoletoPaymentStrategy(int dueDays) {
        this(dueDays, Clock.systemDefaultZone());
    }

    public BoletoPaymentStrategy(int dueDays, Clock clock) {
        super(PaymentMethod.BOLETO, BoletoPaymentData.class);
        if (dueDays < 1) {
            throw new IllegalArgumentException("O prazo de vencimento deve ser de pelo menos 1 dia.");
        }
        this.dueDays = dueDays;
        this.clock = clock;
    }

    @Override
    protected PaymentResult process(Order order, BoletoPaymentData data) {
        String raw = data.payerDocument();
        if (raw == null || !raw.matches("[\\d.\\-/\\s]+")) {
            throw new InvalidPaymentDataException("Documento do pagador inválido: informe um CPF ou CNPJ.");
        }
        int digitCount = raw.replaceAll("\\D", "").length();
        if (digitCount != 11 && digitCount != 14) {
            throw new InvalidPaymentDataException("O documento do pagador deve ter 11 (CPF) ou 14 (CNPJ) dígitos.");
        }

        LocalDate dueDate = LocalDate.now(clock).plusDays(dueDays);
        return PaymentResult.pending(order, getMethod(), Money.ZERO, newTransactionCode("BOL"),
                "Boleto gerado (simulação) com vencimento em " + dueDate.format(DATE_FORMAT)
                        + ". Aguardando compensação.");
    }
}
