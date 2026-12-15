package com.example.fileconverterservice.converter;


public interface FileConverter {

    boolean supports(String extension);

    byte[] convert(byte[] content, String filename);
}
