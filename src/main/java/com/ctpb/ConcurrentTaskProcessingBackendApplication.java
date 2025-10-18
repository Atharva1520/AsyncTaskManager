package com.ctpb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.Async;

@Async
@SpringBootApplication
public class ConcurrentTaskProcessingBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(ConcurrentTaskProcessingBackendApplication.class, args);
	}

}
