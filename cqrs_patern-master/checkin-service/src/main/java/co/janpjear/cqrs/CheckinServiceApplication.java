package co.janpjear.cqrs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@Slf4j
@SpringBootApplication
@EnableKafka
public class CheckinServiceApplication {

	public static void main(String[] args) {
		log.info("Iniciando Check-in Service - Command Side");
		SpringApplication.run(CheckinServiceApplication.class, args);
	}

}
