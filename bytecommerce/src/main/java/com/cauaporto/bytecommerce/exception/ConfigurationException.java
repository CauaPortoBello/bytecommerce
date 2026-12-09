package com.cauaporto.bytecommerce.exception;

/** Configuração da aplicação ausente ou inválida. */
public class ConfigurationException extends ByteCommerceException {

    private static final long serialVersionUID = 1L;

    public ConfigurationException(String message) {
        super(message);
    }
}
