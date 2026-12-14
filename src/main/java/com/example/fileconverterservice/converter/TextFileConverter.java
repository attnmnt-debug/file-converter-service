package com.example.fileconverterservice.converter;

import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

@Component
public class TextFileConverter implements FileConverter {

    private static final String FONT_PATH = "fonts/arial.ttf";

    @Override
    public boolean supports(String extension) {
        return "txt".equalsIgnoreCase(extension);
    }

    @Override
    public byte[] convert(byte[] content, String fileName) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            BaseFont baseFont = BaseFont.createFont(FONT_PATH, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            Font font = new Font(baseFont, 12);

            String text = new String(content, StandardCharsets.UTF_8);
            document.add(new Paragraph(text, font));

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Ошибка конвертации TXT файла" + fileName, e);
        }
    }
}
