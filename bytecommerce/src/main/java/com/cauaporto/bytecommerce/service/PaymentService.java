package com.cauaporto.bytecommerce.service;

import com.cauaporto.bytecommerce.exception.InvalidPaymentDataException;
import com.cauaporto.bytecommerce.factory.PaymentProcessorFactory;
import com.cauaporto.bytecommerce.factory.PaymentProcessorFactoryRegistry;
import com.cauaporto.bytecommerce.model.Order;
import com.cauaporto.bytecommerce.model.PaymentData;
import com.cauaporto.bytecommerce.model.PaymentResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Processa pagamentos: escolhe a fábrica pelo método informado (Factory Method), executa a estratégia
 * (Strategy) e guarda o histórico de resultados por pedido.
 */
public class PaymentService {

    private final PaymentProcessorFactoryRegistry registry;
    private final Map<String, List<PaymentResult>> history = new HashMap<>();

    public PaymentService(PaymentProcessorFactoryRegistry registry) {
        this.registry = registry;
    }

    public PaymentResult process(Order order, PaymentData data) {
        if (data == null) {
            throw new InvalidPaymentDataException("Os dados de pagamento são obrigatórios.");
        }
        PaymentProcessorFactory factory = registry.forMethod(data.method());
        PaymentResult result = factory.processPayment(order, data);
        history.computeIfAbsent(order.getId(), id -> new ArrayList<>()).add(result);
        return result;
    }

    /** Resultado do processamento mais recente do pedido, se houver. */
    public Optional<PaymentResult> findLatestResult(String orderId) {
        List<PaymentResult> results = history.get(orderId);
        if (results == null || results.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(results.get(results.size() - 1));
    }

    /** Todas as tentativas de pagamento do pedido, da mais antiga à mais recente. */
    public List<PaymentResult> findHistory(String orderId) {
        return Collections.unmodifiableList(history.getOrDefault(orderId, Collections.emptyList()));
    }
}
