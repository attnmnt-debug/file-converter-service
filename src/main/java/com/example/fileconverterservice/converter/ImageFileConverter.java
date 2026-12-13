package com.example.fileconverterservice.converter;


import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.Document;
import com.lowagie.text.Image;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Set;

@Component
public class ImageFileConverter implements FileConverter {

    private static final Set<String> SUPPORTED = Set.of("png", "jpg", "jpeg");

    @Override
    public boolean supports(String extension) {
        return extension != null && SUPPORTED.contains(extension.toLowerCase());
    }

    @Override
    public byte[] convert (byte[] content, String fileName) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayInputStream in = new ByteArrayInputStream(content)) {

            BufferedImage bufferedImage = ImageIO.read(in);
            if(bufferedImage == null) {
                throw new IllegalArgumentException("Не удалось прочитать сообщение" + fileName);
            }

            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            Image image = Image.getInstance(content);
            float usableWidth = document.getPageSize().getWidth() - document.leftMargin() - document.rightMargin();
            float usableHeight = document.getPageSize().getHeight() - document.topMargin() - document.bottomMargin();
            image.scaleToFit(usableWidth, usableHeight);

            document.add(image);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Ошибка конвертации изображения: " +  fileName, e);
        }
    }
}
