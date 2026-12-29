package ro.univ.backendorar.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.LoginRequest;
import ro.univ.backendorar.dto.LoginResponse;
import ro.univ.backendorar.model.Utilizator;
import ro.univ.backendorar.repository.UtilizatorRepository;
import ro.univ.backendorar.service.TokenService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UtilizatorRepository utilizatorRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Utilizator utilizator = utilizatorRepository.findByUsername(request.username())
                .filter(u -> passwordEncoder.matches(request.parola(), u.getParolaHash()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Utilizator sau parola incorecte."));

        TokenService.Token token = tokenService.genereaza(utilizator);
        return new LoginResponse(token.valoare(), "Bearer", token.expiraLa());
    }
}
