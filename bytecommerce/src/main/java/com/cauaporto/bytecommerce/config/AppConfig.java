package com.cauaporto.bytecommerce.config;

import com.cauaporto.bytecommerce.exception.ConfigurationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Properties;

/**
 * Padrão <b>Singleton</b>: ponto único e imutável de acesso às configurações da aplicação.
 *
 * <p>A instância é criada de forma preguiçosa e thread-safe (idiom "initialization-on-demand holder")
 * a partir do arquivo {@code application.properties}.</p>
 */
public final class AppConfig {

    private static final String PROPERTIES_FILE = "application.properties";

    private final String storeName;
    private final String currencySymbol;
    private final int maxDistinctItemsPerOrder;
    private final int maxQuantityPerItem;
    private final BigDecimal minimumOrderValue;
    private final BigDecimal pixDiscountPercent;
    private final int maxCardInstallments;
    private final int boletoDueDays;

    private AppConfig() {
        this(loadProperties());
    }

    /** Visível apenas ao pacote: permite testar a leitura de propriedades sem violar o Singleton público. */
    AppConfig(Properties properties) {
        this.storeName = requireText(properties, "store.name");
        this.currencySymbol = requireText(properties, "currency.symbol");
        this.maxDistinctItemsPerOrder = requireInt(properties, "order.max-distinct-items", 1);
        this.maxQuantityPerItem = requireInt(properties, "order.max-quantity-per-item", 1);
        this.minimumOrderValue = requireDecimal(properties, "order.minimum-value", BigDecimal.ZERO, null);
        this.pixDiscountPercent = requireDecimal(properties, "payment.pix.discount-percent",
                BigDecimal.ZERO, BigDecimal.valueOf(100));
        this.maxCardInstallments = requireInt(properties, "payment.card.max-installments", 1);
        this.boletoDueDays = requireInt(properties, "payment.boleto.due-days", 1);
    }

    private static final class Holder {
        private static final AppConfig INSTANCE = new AppConfig();

        private Holder() {
        }
    }

    /** Retorna a única instância de configuração da aplicação. */
    public static AppConfig getInstance() {
        return Holder.INSTANCE;
    }

    public String getStoreName() {
        return storeName;
    }

    public String getCurrencySymbol() {
        return currencySymbol;
    }

    public int getMaxDistinctItemsPerOrder() {
        return maxDistinctItemsPerOrder;
    }

    public int getMaxQuantityPerItem() {
        return maxQuantityPerItem;
    }

    public BigDecimal getMinimumOrderValue() {
        return minimumOrderValue;
    }

    /** Percentual de desconto (0 a 100) concedido em pagamentos via PIX. */
    public BigDecimal getPixDiscountPercent() {
        return pixDiscountPercent;
    }

    public int getMaxCardInstallments() {
        return maxCardInstallments;
    }

    public int getBoletoDueDays() {
        return boletoDueDays;
    }

    /** Formata um valor monetário no padrão brasileiro, por exemplo {@code R$ 1.234,50}. */
    public String formatMoney(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator('.');
        DecimalFormat format = new DecimalFormat("#,##0.00", symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return currencySymbol + " " + format.format(value);
    }

    private static Properties loadProperties() {
        try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (input == null) {
                throw new ConfigurationException("Arquivo de configuração não encontrado: " + PROPERTIES_FILE);
            }
            Properties properties = new Properties();
            try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            return properties;
        } catch (IOException e) {
            throw new ConfigurationException("Falha ao ler o arquivo de configuração: " + e.getMessage());
        }
    }

    private static String requireText(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new ConfigurationException("Propriedade obrigatória ausente: " + key);
        }
        return value.trim();
    }

    private static int requireInt(Properties properties, String key, int minimum) {
        String text = requireText(properties, key);
        try {
            int value = Integer.parseInt(text);
            if (value < minimum) {
                throw new ConfigurationException("A propriedade " + key + " deve ser >= " + minimum + ".");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ConfigurationException("A propriedade " + key + " deve ser um número inteiro: " + text);
        }
    }

    private static BigDecimal requireDecimal(Properties properties, String key, BigDecimal minimum,
                                             BigDecimal maximum) {
        String text = requireText(properties, key);
        try {
            BigDecimal value = new BigDecimal(text);
            if (value.compareTo(minimum) < 0 || (maximum != null && value.compareTo(maximum) > 0)) {
                throw new ConfigurationException("A propriedade " + key + " está fora do intervalo permitido.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ConfigurationException("A propriedade " + key + " deve ser numérica: " + text);
        }
    }
}
