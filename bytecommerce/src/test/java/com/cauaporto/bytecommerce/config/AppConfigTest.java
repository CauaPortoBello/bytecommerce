package com.cauaporto.bytecommerce.config;

import com.cauaporto.bytecommerce.exception.ConfigurationException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    private static Properties validProperties() {
        Properties properties = new Properties();
        properties.setProperty("store.name", "Loja Teste");
        properties.setProperty("currency.symbol", "R$");
        properties.setProperty("order.max-distinct-items", "5");
        properties.setProperty("order.max-quantity-per-item", "3");
        properties.setProperty("order.minimum-value", "20.50");
        properties.setProperty("payment.pix.discount-percent", "10");
        properties.setProperty("payment.card.max-installments", "6");
        properties.setProperty("payment.boleto.due-days", "7");
        return properties;
    }

    @Test
    void getInstance_returnsSameInstanceEveryTime() {
        assertSame(AppConfig.getInstance(), AppConfig.getInstance());
    }

    @Test
    void getInstance_isSafeAcrossThreads() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            Callable<AppConfig> task = AppConfig::getInstance;
            List<Future<AppConfig>> futures = new ArrayList<>();
            for (int i = 0; i < 32; i++) {
                futures.add(pool.submit(task));
            }
            Set<AppConfig> instances = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Future<AppConfig> future : futures) {
                instances.add(future.get());
            }
            assertEquals(1, instances.size());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void constructors_arePrivateOrPackageOnly() {
        for (Constructor<?> constructor : AppConfig.class.getDeclaredConstructors()) {
            assertTrue(!Modifier.isPublic(constructor.getModifiers()),
                    "O Singleton não pode expor construtores públicos");
        }
    }

    @Test
    void defaultConfiguration_isLoadedFromPropertiesFile() {
        AppConfig config = AppConfig.getInstance();
        assertEquals("ByteCommerce", config.getStoreName());
        assertEquals("R$", config.getCurrencySymbol());
        assertEquals(10, config.getMaxDistinctItemsPerOrder());
        assertEquals(10, config.getMaxQuantityPerItem());
        assertEquals(0, new BigDecimal("10.00").compareTo(config.getMinimumOrderValue()));
        assertEquals(0, new BigDecimal("5").compareTo(config.getPixDiscountPercent()));
        assertEquals(12, config.getMaxCardInstallments());
        assertEquals(3, config.getBoletoDueDays());
    }

    @Test
    void constructor_readsCustomProperties() {
        AppConfig config = new AppConfig(validProperties());
        assertEquals("Loja Teste", config.getStoreName());
        assertEquals(5, config.getMaxDistinctItemsPerOrder());
        assertEquals(3, config.getMaxQuantityPerItem());
        assertEquals(new BigDecimal("20.50"), config.getMinimumOrderValue());
        assertEquals(new BigDecimal("10"), config.getPixDiscountPercent());
        assertEquals(6, config.getMaxCardInstallments());
        assertEquals(7, config.getBoletoDueDays());
    }

    @Test
    void constructor_rejectsMissingProperty() {
        Properties properties = validProperties();
        properties.remove("store.name");
        assertThrows(ConfigurationException.class, () -> new AppConfig(properties));
    }

    @Test
    void constructor_rejectsNonNumericValue() {
        Properties properties = validProperties();
        properties.setProperty("payment.card.max-installments", "doze");
        assertThrows(ConfigurationException.class, () -> new AppConfig(properties));
    }

    @Test
    void constructor_rejectsOutOfRangeValues() {
        Properties discount = validProperties();
        discount.setProperty("payment.pix.discount-percent", "150");
        assertThrows(ConfigurationException.class, () -> new AppConfig(discount));

        Properties quantity = validProperties();
        quantity.setProperty("order.max-quantity-per-item", "0");
        assertThrows(ConfigurationException.class, () -> new AppConfig(quantity));
    }

    @Test
    void formatMoney_usesBrazilianFormat() {
        AppConfig config = AppConfig.getInstance();
        assertEquals("R$ 1.234,50", config.formatMoney(new BigDecimal("1234.5")));
        assertEquals("R$ 0,00", config.formatMoney(BigDecimal.ZERO));
        assertEquals("R$ 1.000.000,00", config.formatMoney(new BigDecimal("1000000")));
    }
}
