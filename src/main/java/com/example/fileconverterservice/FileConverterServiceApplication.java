package com.example.fileconverterservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FileConverterServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FileConverterServiceApplication.class, args);
	}

}
