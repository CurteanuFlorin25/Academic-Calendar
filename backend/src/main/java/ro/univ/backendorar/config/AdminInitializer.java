package ro.univ.backendorar.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import ro.univ.backendorar.model.Rol;
import ro.univ.backendorar.model.Utilizator;
import ro.univ.backendorar.repository.UtilizatorRepository;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UtilizatorRepository utilizatorRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String username;

    @Value("${app.admin.parola}")
    private String parola;

    @Override
    public void run(String... args) {
        if (utilizatorRepository.count() > 0) {
            return;
        }
        utilizatorRepository.save(Utilizator.builder()
                .username(username)
                .parolaHash(passwordEncoder.encode(parola))
                .rol(Rol.ADMIN)
                .build());
        log.info("Utilizatorul initial '{}' (ADMIN) a fost creat.", username);
    }
}
