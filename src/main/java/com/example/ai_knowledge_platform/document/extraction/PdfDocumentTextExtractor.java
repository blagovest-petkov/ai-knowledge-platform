package com.example.ai_knowledge_platform.document.extraction;

import java.io.IOException;
import java.io.InputStream;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

/** {@link DocumentTextExtractor} for PDF documents, backed by Apache PDFBox. */
@Component
public class PdfDocumentTextExtractor implements DocumentTextExtractor {

    private static final Pattern CONTROL_CHARACTERS = Pattern.compile("[\\p{Cc}&&[^\\n\\t]]");
    private static final Pattern TRAILING_WHITESPACE =
            Pattern.compile("[ \\t]+$", Pattern.MULTILINE);
    private static final Pattern EXCESS_BLANK_LINES = Pattern.compile("\\n{3,}");

    @Override
    public String extract(InputStream document) {
        String text = normalize(readText(document));
        if (text.isEmpty()) {
            throw new NoExtractableTextException("PDF contains no extractable text");
        }
        return text;
    }

    private static String readText(InputStream document) {
        try (PDDocument pdf = Loader.loadPDF(new RandomAccessReadBuffer(document))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setLineSeparator("\n");
            stripper.setPageEnd("\n\n");
            return stripper.getText(pdf);
        } catch (InvalidPasswordException e) {
            throw new DocumentTextExtractionException("PDF is password-protected", e);
        } catch (IOException | RuntimeException e) {
            throw new DocumentTextExtractionException("PDF could not be read", e);
        }
    }

    /**
     * Normalizes extracted text: unifies line endings, replaces non-breaking spaces, removes
     * control characters, strips trailing whitespace from lines, collapses runs of blank lines and
     * trims the result.
     */
    static String normalize(String text) {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n').replace(' ', ' ');
        normalized = CONTROL_CHARACTERS.matcher(normalized).replaceAll("");
        normalized = TRAILING_WHITESPACE.matcher(normalized).replaceAll("");
        normalized = EXCESS_BLANK_LINES.matcher(normalized).replaceAll("\n\n");
        return normalized.strip();
    }
}
