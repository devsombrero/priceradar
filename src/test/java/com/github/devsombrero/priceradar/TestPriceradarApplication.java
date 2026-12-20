package com.github.devsombrero.priceradar;

import org.springframework.boot.SpringApplication;

public class TestPriceradarApplication {

	public static void main(String[] args) {
		SpringApplication.from(PriceradarApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
