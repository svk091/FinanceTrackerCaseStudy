package com.financetracker.service;

import com.financetracker.entity.Transaction;
import com.financetracker.entity.User;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final TransactionService transactionService;

    public byte[] exportMonthlyExpensesCsv(User user, int year, int month) throws IOException {
        List<Transaction> expenses = transactionService.getExpenseTransactionsForMonth(user, year, month);

        StringWriter writer = new StringWriter();
        try (CSVPrinter csvPrinter = new CSVPrinter(writer,
                CSVFormat.DEFAULT.builder()
                        .setHeader("Date", "Description", "Category", "Amount")
                        .build())) {

            for (Transaction t : expenses) {
                csvPrinter.printRecord(
                        t.getTransactionDate().format(DATE_FORMAT),
                        t.getDescription(),
                        t.getCategory().getName(),
                        t.getAmount());
            }
        }

        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportMonthlyExpensesPdf(User user, int year, int month) throws DocumentException {
        List<Transaction> expenses = transactionService.getExpenseTransactionsForMonth(user, year, month);
        BigDecimal total = expenses.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PdfWriter.getInstance(document, outputStream);

        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

        Paragraph title = new Paragraph(
                String.format("Monthly Expense Report - %d/%02d", year, month), titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(20);
        document.add(title);

        Paragraph userInfo = new Paragraph("User: " + user.getFullName() + " (" + user.getEmail() + ")", normalFont);
        userInfo.setSpacingAfter(15);
        document.add(userInfo);

        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{2, 4, 3, 2});

        addTableHeader(table, headerFont, "Date", "Description", "Category", "Amount");

        for (Transaction t : expenses) {
            table.addCell(new PdfPCell(new Phrase(t.getTransactionDate().format(DATE_FORMAT), normalFont)));
            table.addCell(new PdfPCell(new Phrase(t.getDescription(), normalFont)));
            table.addCell(new PdfPCell(new Phrase(t.getCategory().getName(), normalFont)));
            table.addCell(new PdfPCell(new Phrase("$" + t.getAmount(), normalFont)));
        }

        document.add(table);

        Paragraph totalParagraph = new Paragraph(
                String.format("\nTotal Expenses: $%s", total), headerFont);
        totalParagraph.setSpacingBefore(15);
        document.add(totalParagraph);

        document.close();
        return outputStream.toByteArray();
    }

    private void addTableHeader(PdfPTable table, Font font, String... headers) {
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, font));
            cell.setBackgroundColor(new java.awt.Color(220, 220, 220));
            cell.setPadding(5);
            table.addCell(cell);
        }
    }
}
