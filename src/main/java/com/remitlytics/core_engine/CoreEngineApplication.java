package com.remitlytics.core_engine;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@OpenAPIDefinition(
		info = @Info(title = "Remitlytics Ledger API", version = "1.0",
				description = "Multi-tenant double-entry ledger API")
)
@EnableAsync
@EnableScheduling
public class CoreEngineApplication {

	public static void main(String[] args) {
		SpringApplication.run(CoreEngineApplication.class, args);

	}
	@Bean
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}
}
