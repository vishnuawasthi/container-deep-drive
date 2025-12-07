package com.app.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GreetingController {

	@GetMapping("/greet-me/{name}")
	public ResponseEntity<String> greetMe(@PathVariable String name) {
		String body = "Good Morning %s".formatted(name);
		ResponseEntity<String> httpResponse = new ResponseEntity<String>(body, HttpStatus.OK);
		return httpResponse;
	}

}
