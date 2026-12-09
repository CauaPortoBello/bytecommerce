package com.cauaporto.bytecommerce;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    @Test
    void main_runsTheCompleteDemonstrationWithoutUnexpectedResults() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            Main.main(new String[0]);
        } finally {
            System.setOut(original);
        }
        String output = buffer.toString(StandardCharsets.UTF_8);

        assertTrue(output.contains("Pagamento APROVADO"));
        assertTrue(output.contains("Pagamento RECUSADO"));
        assertTrue(output.contains("Pagamento PENDENTE"));
        assertTrue(output.contains("ERRO TRATADO"));
        assertTrue(output.contains("ORD-0001"));
        assertTrue(output.contains("Aguardando pagamento"));
        assertFalse(output.contains("INESPERADO"));
    }
}
