package com.saad.releveservice.service;

import com.saad.releveservice.dto.StatementDetailResponse;
import com.saad.releveservice.dto.StatementLineResponse;
import com.saad.releveservice.entities.OperationType;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StatementPdfServiceTest {

    private final StatementPdfService service = new StatementPdfService();

    @Test
    void rendersStatementPdfWithBalancesTotalsAndOperations() throws Exception {
        StatementDetailResponse statement = new StatementDetailResponse(
                7L, "acc-1", "2026-11",
                new BigDecimal("620.00"),
                new BigDecimal("749.25"),
                new BigDecimal("250.00"),
                new BigDecimal("120.75"),
                Instant.parse("2026-12-01T10:00:00Z"),
                List.of(
                        new StatementLineResponse(1L, 10L, OperationType.CREDIT,
                                new BigDecimal("250.00"), Instant.parse("2026-11-05T09:30:00Z")),
                        new StatementLineResponse(2L, 11L, OperationType.DEBIT,
                                new BigDecimal("80.50"), Instant.parse("2026-11-12T14:15:00Z"))));

        byte[] pdf = service.render(statement);

        assertTrue(new String(pdf, 0, 5, StandardCharsets.ISO_8859_1).startsWith("%PDF-"));
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Relevé de compte"));
            assertTrue(text.contains("acc-1"));
            assertTrue(text.contains("2026-11"));
            assertTrue(text.contains("620.00"));
            assertTrue(text.contains("749.25"));
            assertTrue(text.contains("250.00"));
            assertTrue(text.contains("120.75"));
            assertTrue(text.contains("CREDIT"));
            assertTrue(text.contains("DEBIT"));
        }
    }
}
