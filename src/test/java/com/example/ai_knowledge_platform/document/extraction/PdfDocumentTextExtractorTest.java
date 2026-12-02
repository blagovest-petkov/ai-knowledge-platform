package com.example.ai_knowledge_platform.document.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

class PdfDocumentTextExtractorTest {

    private final PdfDocumentTextExtractor extractor = new PdfDocumentTextExtractor();

    @Test
    void extractsTextFromSinglePagePdf() throws IOException {
        byte[] pdf = pdfWithPages(List.of("Hello knowledge platform"));

        String text = extractor.extract(new ByteArrayInputStream(pdf));

        assertThat(text).isEqualTo("Hello knowledge platform");
    }

    @Test
    void extractsAllPagesInOrder() throws IOException {
        byte[] pdf = pdfWithPages(List.of("First page", "Second page", "Third page"));

        String text = extractor.extract(new ByteArrayInputStream(pdf));

        assertThat(text).containsSubsequence("First page", "Second page", "Third page");
    }

    @Test
    void extractsMultipleLinesFromOnePage() throws IOException {
        byte[] pdf = pdfWithPages(List.of("Line one\nLine two"));

        String text = extractor.extract(new ByteArrayInputStream(pdf));

        assertThat(text).isEqualTo("Line one\nLine two");
    }

    @Test
    void preservesSpecialCharacters() throws IOException {
        byte[] pdf = pdfWithPages(List.of("Café naïve – 5 €"));

        String text = extractor.extract(new ByteArrayInputStream(pdf));

        assertThat(text).isEqualTo("Café naïve – 5 €");
    }

    @Test
    void throwsWhenPdfHasNoText() throws IOException {
        byte[] pdf = pdfWithPages(List.of(""));

        assertThatThrownBy(() -> extractor.extract(new ByteArrayInputStream(pdf)))
                .isInstanceOf(NoExtractableTextException.class);
    }

    @Test
    void throwsWhenPdfHasOnlyWhitespace() throws IOException {
        byte[] pdf = pdfWithPages(List.of("   ", "  "));

        assertThatThrownBy(() -> extractor.extract(new ByteArrayInputStream(pdf)))
                .isInstanceOf(NoExtractableTextException.class);
    }

    @Test
    void throwsWhenContentIsNotAPdf() {
        byte[] notPdf = "this is not a pdf".getBytes(StandardCharsets.UTF_8);

        assertUnreadable(new ByteArrayInputStream(notPdf));
    }

    @Test
    void throwsWhenContentIsEmpty() {
        assertUnreadable(new ByteArrayInputStream(new byte[0]));
    }

    @Test
    void throwsWhenPdfIsTruncated() throws IOException {
        byte[] pdf = pdfWithPages(List.of("Some text"));
        byte[] truncated = Arrays.copyOf(pdf, 20);

        assertUnreadable(new ByteArrayInputStream(truncated));
    }

    @Test
    void throwsWhenPdfIsPasswordProtected() throws IOException {
        byte[] pdf = passwordProtectedPdf("Secret text");

        assertThatThrownBy(() -> extractor.extract(new ByteArrayInputStream(pdf)))
                .isInstanceOf(DocumentTextExtractionException.class)
                .isNotInstanceOf(NoExtractableTextException.class)
                .hasMessageContaining("password");
    }

    @Test
    void throwsWhenStreamCannotBeRead() {
        InputStream failing =
                new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("read failed");
                    }
                };

        assertUnreadable(failing);
    }

    @Test
    void normalizeUnifiesLineEndings() {
        assertThat(PdfDocumentTextExtractor.normalize("a\r\nb\rc\nd")).isEqualTo("a\nb\nc\nd");
    }

    @Test
    void normalizeStripsTrailingWhitespaceFromLines() {
        assertThat(PdfDocumentTextExtractor.normalize("a  \t\nb ")).isEqualTo("a\nb");
    }

    @Test
    void normalizeCollapsesExcessBlankLines() {
        assertThat(PdfDocumentTextExtractor.normalize("a\n\n\n\n\nb\n\nc"))
                .isEqualTo("a\n\nb\n\nc");
    }

    @Test
    void normalizeRemovesControlCharactersButKeepsTabs() {
        assertThat(PdfDocumentTextExtractor.normalize("a\u0000b\u0007c\td")).isEqualTo("abc\td");
    }

    @Test
    void normalizeReplacesNonBreakingSpaces() {
        assertThat(PdfDocumentTextExtractor.normalize("a b")).isEqualTo("a b");
    }

    @Test
    void normalizeTrimsLeadingAndTrailingWhitespace() {
        assertThat(PdfDocumentTextExtractor.normalize("\n\n  text  \n\n")).isEqualTo("text");
    }

    @Test
    void normalizeReturnsEmptyStringForWhitespaceOnlyText() {
        assertThat(PdfDocumentTextExtractor.normalize(" \n\t\r\n ")).isEmpty();
    }

    private void assertUnreadable(InputStream content) {
        assertThatThrownBy(() -> extractor.extract(content))
                .isInstanceOf(DocumentTextExtractionException.class)
                .isNotInstanceOf(NoExtractableTextException.class);
    }

    private static byte[] pdfWithPages(List<String> pages) throws IOException {
        try (PDDocument document = new PDDocument()) {
            for (String pageText : pages) {
                addPage(document, pageText);
            }
            return save(document);
        }
    }

    private static byte[] passwordProtectedPdf(String text) throws IOException {
        try (PDDocument document = new PDDocument()) {
            addPage(document, text);
            StandardProtectionPolicy policy =
                    new StandardProtectionPolicy("owner", "user", new AccessPermission());
            policy.setEncryptionKeyLength(256);
            document.protect(policy);
            return save(document);
        }
    }

    private static void addPage(PDDocument document, String text) throws IOException {
        PDPage page = new PDPage();
        document.addPage(page);
        if (text.isEmpty()) {
            return;
        }
        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            content.beginText();
            content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
            content.setLeading(14);
            content.newLineAtOffset(72, 700);
            for (String line : text.split("\n")) {
                content.showText(line);
                content.newLine();
            }
            content.endText();
        }
    }

    private static byte[] save(PDDocument document) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.save(out);
        return out.toByteArray();
    }
}
