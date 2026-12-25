package com.patchsmith;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PatchsmithApplication {

	public static void main(String[] args) {
		// PostgreSQL rejects the old name "Asia/Calcutta" that Windows gives Java
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(PatchsmithApplication.class, args);
	}

}
