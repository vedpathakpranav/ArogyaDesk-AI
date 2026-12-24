package com.arogyadesk.service;

import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ConfigurationMissingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class OcrAndPdfExtractionService {

    private static final int MIN_READABLE_PDF_CHARS = 40;
    private static final int MAX_OCR_PDF_PAGES = 10;

    @Value("${app.ocr.tesseract-path:tesseract}")
    private String configuredTesseractPath;

    @Value("${app.ocr.tessdata-prefix:}")
    private String configuredTessdataPrefix;

    public ExtractionResult extractText(String filePath, String fileType) {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new ApiException("Report file not found for extraction.", HttpStatus.NOT_FOUND);
        }

        if ("PDF".equalsIgnoreCase(fileType)) {
            return extractFromPdf(file);
        } else {
            String ocrText = runTesseractOcr(file);
            ExtractionResult result = new ExtractionResult();
            result.extractionMethod = "TESSERACT_OCR";
            result.extractedText = ocrText;
            result.confidenceNote = buildConfidenceNote(ocrText, "Image OCR");
            return result;
        }
    }

    private ExtractionResult extractFromPdf(File pdfFile) {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String directText = stripper.getText(document);
            String trimmedDirect = directText != null ? directText.replaceAll("\\s+", "") : "";

            if (trimmedDirect.length() >= MIN_READABLE_PDF_CHARS) {
                ExtractionResult result = new ExtractionResult();
                result.extractionMethod = "PDFBOX_TEXT";
                result.extractedText = directText.trim();
                result.confidenceNote = "Direct text extracted cleanly from text-based PDF.";
                return result;
            }

            // Scanned PDF fallback: render pages and run Tesseract OCR
            PDFRenderer renderer = new PDFRenderer(document);
            int totalPages = Math.min(document.getNumberOfPages(), MAX_OCR_PDF_PAGES);
            StringBuilder ocrCombined = new StringBuilder();

            for (int page = 0; page < totalPages; page++) {
                BufferedImage image = renderer.renderImageWithDPI(page, 250, ImageType.RGB);
                Path tempImg = Files.createTempFile("arogyadesk_pdf_page_", ".png");
                try {
                    ImageIO.write(image, "png", tempImg.toFile());
                    String pageText = runTesseractOcr(tempImg.toFile());
                    ocrCombined.append("--- Page ").append(page + 1).append(" ---\n")
                            .append(pageText).append("\n");
                } finally {
                    Files.deleteIfExists(tempImg);
                }
            }

            String combinedText = ocrCombined.toString().trim();
            ExtractionResult result = new ExtractionResult();
            result.extractionMethod = "PDF_OCR";
            result.extractedText = combinedText;
            result.confidenceNote = buildConfidenceNote(combinedText, "Scanned PDF OCR (" + totalPages + " page(s))");
            return result;
        } catch (ConfigurationMissingException e) {
            throw e;
        } catch (IOException e) {
            throw new ApiException("Unable to read PDF file: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    private String runTesseractOcr(File imageFile) {
        String tesseractExe = resolveTesseractExecutable();
        List<String> command = new ArrayList<>();
        command.add(tesseractExe);
        command.add(imageFile.getAbsolutePath());
        command.add("stdout");
        command.add("-l");
        command.add("eng");
        command.add("--psm");
        command.add("6");

        ProcessBuilder pb = new ProcessBuilder(command);
        String tessdata = resolveTessdataPrefix(tesseractExe);
        if (tessdata != null && !tessdata.isBlank()) {
            pb.environment().put("TESSDATA_PREFIX", tessdata);
        }
        pb.redirectErrorStream(false);

        try {
            Process process = pb.start();
            StringBuilder stdout = new StringBuilder();
            StringBuilder stderr = new StringBuilder();

            try (BufferedReader outReader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
                 BufferedReader errReader = new BufferedReader(new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = outReader.readLine()) != null) {
                    stdout.append(line).append("\n");
                }
                while ((line = errReader.readLine()) != null) {
                    stderr.append(line).append("\n");
                }
            }

            boolean finished = process.waitFor(45, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ApiException("Tesseract OCR timed out while processing the report.", HttpStatus.REQUEST_TIMEOUT);
            }

            if (process.exitValue() != 0) {
                throw new ApiException("Tesseract OCR failed: " + stderr.toString().trim(), HttpStatus.INTERNAL_SERVER_ERROR);
            }

            return stdout.toString().trim();
        } catch (IOException e) {
            throw new ConfigurationMissingException(
                    "Tesseract OCR executable could not be started (" + tesseractExe + "). Please install Tesseract OCR or set TESSERACT_PATH.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("OCR processing was interrupted.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private String resolveTesseractExecutable() {
        if (configuredTesseractPath != null && !configuredTesseractPath.isBlank() && !"tesseract".equalsIgnoreCase(configuredTesseractPath.trim())) {
            if (Files.exists(Path.of(configuredTesseractPath.trim()))) {
                return configuredTesseractPath.trim();
            }
        }
        // Check common Windows locations & PATH
        List<String> candidates = List.of(
                "C:\\Program Files\\Tesseract-OCR\\tesseract.exe",
                "D:\\anaconda3\\Library\\bin\\tesseract.exe",
                "C:\\Users\\" + System.getProperty("user.name") + "\\AppData\\Local\\Programs\\Tesseract-OCR\\tesseract.exe"
        );
        for (String candidate : candidates) {
            if (Files.exists(Path.of(candidate))) {
                return candidate;
            }
        }
        return "tesseract";
    }

    private String resolveTessdataPrefix(String tesseractExe) {
        if (configuredTessdataPrefix != null && !configuredTessdataPrefix.isBlank()
                && Files.isDirectory(Path.of(configuredTessdataPrefix.trim()))) {
            return configuredTessdataPrefix.trim();
        }
        if (tesseractExe.contains("anaconda3")) {
            Path p = Path.of("D:\\anaconda3\\Library\\share\\tessdata");
            if (Files.isDirectory(p)) {
                return p.toString();
            }
        }
        Path standard = Path.of("C:\\Program Files\\Tesseract-OCR\\tessdata");
        if (Files.isDirectory(standard)) {
            return standard.toString();
        }
        return "";
    }

    private String buildConfidenceNote(String text, String source) {
        if (text == null || text.replaceAll("\\s+", "").length() < 25) {
            return source + " yielded very little readable text. Manual verification recommended.";
        }
        return source + " completed successfully.";
    }

    public static class ExtractionResult {
        public String extractionMethod;
        public String extractedText;
        public String confidenceNote;
    }
}
