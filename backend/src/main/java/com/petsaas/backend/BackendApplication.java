package com.petsaas.backend;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendApplication {

	public static void main(String[] args) {
		configureHostedDatabase();
		SpringApplication.run(BackendApplication.class, args);
	}

	private static void configureHostedDatabase() {
		String databaseUrl = System.getenv("DATABASE_URL");
		if (databaseUrl == null || databaseUrl.isBlank()) {
			return;
		}

		URI uri = URI.create(databaseUrl);
		String[] credentials = uri.getRawUserInfo().split(":", 2);
		int port = uri.getPort() == -1 ? 5432 : uri.getPort();
		String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();

		System.setProperty("spring.datasource.url",
				"jdbc:postgresql://" + uri.getHost() + ":" + port + uri.getPath() + query);
		System.setProperty("spring.datasource.username", decode(credentials[0]));
		System.setProperty("spring.datasource.password", credentials.length > 1 ? decode(credentials[1]) : "");
	}

	private static String decode(String value) {
		return URLDecoder.decode(value, StandardCharsets.UTF_8);
	}

}
