package ro.univ.backendorar.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class StatusController {

    private final Instant pornitLa = Instant.now();

    @Value("${spring.application.name:backend-orar}")
    private String numeAplicatie;

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        long secunde = Duration.between(pornitLa, Instant.now()).getSeconds();
        return Map.of(
                "aplicatie", numeAplicatie,
                "versiune", "0.0.1",
                "pornitLa", pornitLa.toString(),
                "uptimeSecunde", secunde,
                "java", System.getProperty("java.version")
        );
    }
}
