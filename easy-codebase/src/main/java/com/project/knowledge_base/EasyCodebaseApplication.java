package com.project.easy_codebase;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
//new one
@EnableAsync
public class EasyCodebaseApplication {

	public static void main(String[] args) {
		SpringApplication.run(EasyCodebaseApplication.class, args);
	}

}
