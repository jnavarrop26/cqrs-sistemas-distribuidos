package co.janpjear.cqrs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class DuplicateDetectorApplication {

	public static void main(String[] args) {
		SpringApplication.run(DuplicateDetectorApplication.class, args);
	}

}
