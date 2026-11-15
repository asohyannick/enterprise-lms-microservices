package com.ecol.cart_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class CartServiceApplication {

	 static void main(String[] args) {
		SpringApplication.run(CartServiceApplication.class, args);
	}

}
