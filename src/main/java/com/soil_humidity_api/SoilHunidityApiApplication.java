package com.soil_humidity_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SoilHunidityApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(SoilHunidityApiApplication.class, args);
	}

}
