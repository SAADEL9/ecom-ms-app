package com.saad.releveservice.service;

import com.saad.releveservice.dto.StatementDetailResponse;
import com.saad.releveservice.dto.StatementLineResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class StatementPdfService {

    private static final ZoneId ZONE = StatementMonths.ZONE;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZONE);
    private static final float MARGIN = 50f;
    private static final float LINE_HEIGHT = 16f;

    public byte[] render(StatementDetailResponse statement) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            Layout layout = new Layout(document, regular, bold);

            layout.line("Relevé de compte", bold, 18);
            layout.line("Compte : " + statement.accountId(), regular, 11);
            layout.line("Mois : " + statement.month(), regular, 11);
            layout.line("Solde d'ouverture : " + statement.openingBalance().toPlainString(), regular, 11);
            layout.blank();
            layout.line("Date                 Type        Montant", bold, 10);
            List<StatementLineResponse> operations = statement.operations();
            for (StatementLineResponse operation : operations) {
                layout.line(String.format("%-20s %-11s %s",
                        DATE_FORMAT.format(operation.operationDate()),
                        operation.type(),
                        operation.amount().toPlainString()), regular, 10);
            }
            layout.blank();
            layout.line("Total crédits : " + statement.totalCredits().toPlainString(), bold, 11);
            layout.line("Total débits : " + statement.totalDebits().toPlainString(), bold, 11);
            layout.line("Solde de clôture : " + statement.closingBalance().toPlainString(), bold, 11);
            layout.close();
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to generate statement PDF", e);
        }
    }

    private static final class Layout {
        private final PDDocument document;
        private final PDFont regular;
        private final PDFont bold;
        private PDPageContentStream content;
        private float y;

        private Layout(PDDocument document, PDFont regular, PDFont bold) throws IOException {
            this.document = document;
            this.regular = regular;
            this.bold = bold;
            newPage();
        }

        private void newPage() throws IOException {
            if (content != null) {
                content.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - MARGIN;
        }

        private void line(String text, PDFont font, float size) throws IOException {
            if (y < MARGIN + LINE_HEIGHT) {
                newPage();
            }
            content.beginText();
            content.setFont(font, size);
            content.newLineAtOffset(MARGIN, y);
            content.showText(text);
            content.endText();
            y -= LINE_HEIGHT;
        }

        private void blank() throws IOException {
            line(" ", regular, 10);
        }

        private void close() throws IOException {
            if (content != null) {
                content.close();
            }
        }
    }
}
