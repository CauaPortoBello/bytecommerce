package com.cauaporto.bytecommerce.model;

/** Ciclo de vida de um pedido. */
public enum OrderStatus {
    CREATED("Criado"),
    AWAITING_PAYMENT("Aguardando pagamento"),
    PAID("Pago"),
    PAYMENT_REFUSED("Pagamento recusado");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /** Somente pedidos novos ou com pagamento recusado podem ser alterados ou finalizados. */
    public boolean isOpenForCheckout() {
        return this == CREATED || this == PAYMENT_REFUSED;
    }
}
