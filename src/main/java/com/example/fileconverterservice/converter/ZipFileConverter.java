package com.example.fileconverterservice.converter;


import com.lowagie.text.Document;
import com.lowagie.text.pdf.PdfCopy;
import com.lowagie.text.pdf.PdfReader;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Component
public class ZipFileConverter implements FileConverter {

    private final FileConversionService conversionService;

    public ZipFileConverter(@Lazy FileConversionService conversionService) {
        this.conversionService = conversionService;
    }

    @Override
    public boolean supports(String extension) {
        return "zip".equalsIgnoreCase(extension);
    }

    @Override
    public byte[] convert(byte[] content, String fileName) {
        List<byte[]> pdfParts = new ArrayList<>();

        try(ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                byte[] entryBytes = zis.readAllBytes();
                byte[] partPdf = conversionService.convertToPdf(entryBytes, entry.getName());
                pdfParts.add(partPdf);
                zis.closeEntry();
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Ошибка распаковки или конвертации ZIP архива: " + fileName, e);
        }

        if (pdfParts.isEmpty()) {
            throw new IllegalArgumentException("ZIP архив пуст: " +  fileName);
        }

        return mergePdfs(pdfParts);
    }

    private byte[] mergePdfs(List<byte[]> pdfParts) {
        try (ByteArrayOutputStream mergedOut = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfCopy copy = new PdfCopy(document, mergedOut);
            document.open();

            for (byte[] pdfBytes : pdfParts) {
                PdfReader reader = new PdfReader(pdfBytes);
                for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                    copy.addPage(copy.getImportedPage(reader, page));
                }
                reader.close();
            }

            document.close();
            return mergedOut.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Ошибка объединения PDF страниц из архива", e);
        }
    }
}
