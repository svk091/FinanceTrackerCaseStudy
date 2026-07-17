package com.financetracker.controller;

import com.financetracker.service.ExportService;
import com.financetracker.util.SecurityUtils;
import com.lowagie.text.DocumentException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @GetMapping("/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam int year,
            @RequestParam int month) throws IOException {

        byte[] data = exportService.exportMonthlyExpensesCsv(
                SecurityUtils.getCurrentUser(), year, month);

        String filename = String.format("expenses_%d_%02d.csv", year, month);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(data);
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam int year,
            @RequestParam int month) throws IOException, DocumentException {

        byte[] data = exportService.exportMonthlyExpensesPdf(
                SecurityUtils.getCurrentUser(), year, month);

        String filename = String.format("expenses_%d_%02d.pdf", year, month);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(data);
    }
}
