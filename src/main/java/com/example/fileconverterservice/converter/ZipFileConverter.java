package com.example.fileconverterservice.converter;


import com.lowagie.text.Document;
import com.lowagie.text.pdf.PdfCopy;
import com.lowagie.text.pdf.PdfReader;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Component
public class ZipFileConverter implements FileConverter {

    private static final long MAX_ENTRY_SIZE_BYTES = 10L * 1024 * 1024;

    private static final long MAX_TOTAL_UNCOMPRESSED_SIZE_BYTES = 50L * 1024 * 1024;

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
        long totalUncompressedSize = 0;

        try(ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }

                byte[] entryBytes = readEntryWithLimits(zis, entry.getName(), totalUncompressedSize);
                totalUncompressedSize += entryBytes.length;

                byte[] partPdf = conversionService.convertToPdf(entryBytes, entry.getName());
                pdfParts.add(partPdf);
                zis.closeEntry();
            }

        } catch (IllegalArgumentException e) {
            throw e;
        }   catch (Exception e) {
            throw new IllegalArgumentException("Ошибка распаковки или конвертации ZIP архива: " + fileName, e);
        }

        if (pdfParts.isEmpty()) {
            throw new IllegalArgumentException("ZIP архив пуст: " +  fileName);
        }

        return mergePdfs(pdfParts);
    }

    private byte[] readEntryWithLimits(ZipInputStream zis, String entryName, long currentTotalSize) throws IOException {
        try (ByteArrayOutputStream entryOut = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            long entrySize = 0;
            int bytesRead;

            while ((bytesRead = zis.read(buffer)) != -1) {
                entrySize += bytesRead;

                if (entrySize > MAX_ENTRY_SIZE_BYTES) {
                    throw new IllegalArgumentException(
                            "Файл внутри превышает максимальный размер  (" + MAX_ENTRY_SIZE_BYTES + " bytes): " + entryName
                    );
                }

                if (currentTotalSize + entrySize > MAX_TOTAL_UNCOMPRESSED_SIZE_BYTES) {
                    throw new IllegalArgumentException(
                            "Общий размер распакованных данных архива превышает лимит (" + MAX_TOTAL_UNCOMPRESSED_SIZE_BYTES + " bytes): "
                    );
                }
                entryOut.write(buffer, 0, bytesRead);
            }
            return entryOut.toByteArray();
        }
    }



    private byte[] mergePdfs(List<byte[]> pdfParts) {
        try (ByteArrayOutputStream mergedOut = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfCopy copy = new PdfCopy(document, mergedOut);
            document.open();
            try {
                for (byte[] pdfBytes : pdfParts) {
                    try (PdfReader reader = new PdfReader(pdfBytes)) {
                        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                            copy.addPage(copy.getImportedPage(reader, page));
                        }
                    }
                }
            } finally {
                if (document.isOpen()) {
                    document.close();
                }
            }
            return mergedOut.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Ошибка объединения PDF страниц из архива", e);
        }
    }
}
