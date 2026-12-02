package com.councilinvoicechecker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BackendApplication {

	public static void main(String[] args) {
	    // ---- TEMPORARY CHECK: remove after testing ----
	    String dbPass = System.getenv("DB_PASSWORD");
	    String apiKey = System.getenv("GEMINI_API_KEY");
	    System.out.println("DB_PASSWORD found?    " + (dbPass != null));
	    System.out.println("DB_PASSWORD length:   " + (dbPass == null ? 0 : dbPass.length()));
	    System.out.println("GEMINI_API_KEY found? " + (apiKey != null));
	    // --
		SpringApplication.run(BackendApplication.class, args);
	}

}
