package com.example.fileconverterservice.converter;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FileConversionService {

    private final List<FileConverter> converters;

    public byte[] convertToPdf(byte[] content, String fileName){
        String extension = extractExtension(fileName);

        FileConverter converter = converters.stream()
                .filter(c -> c.supports(extension))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Неподдерживаемый формат файла: " + fileName));

        return converter.convert(content, fileName);
    }

    private String extractExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            throw new IllegalArgumentException("У файла отсутствует расширение " + fileName);
        }

        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }
}
