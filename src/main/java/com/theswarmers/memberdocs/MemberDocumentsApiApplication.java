package com.theswarmers.memberdocs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MemberDocumentsApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(MemberDocumentsApiApplication.class, args);
	}

}
