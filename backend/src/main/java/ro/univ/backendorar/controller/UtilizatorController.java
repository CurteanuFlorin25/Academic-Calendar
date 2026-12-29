package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.ParolaRequest;
import ro.univ.backendorar.dto.UtilizatorRequest;
import ro.univ.backendorar.dto.UtilizatorResponse;
import ro.univ.backendorar.model.Rol;
import ro.univ.backendorar.model.Utilizator;
import ro.univ.backendorar.repository.UtilizatorRepository;
import ro.univ.backendorar.service.AuditService;

import java.security.Principal;
import java.util.List;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/utilizatori")
@RequiredArgsConstructor
public class UtilizatorController {

    private final UtilizatorRepository utilizatorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @GetMapping
    public List<UtilizatorResponse> getAll() {
        return utilizatorRepository.findAll().stream()
                .map(u -> new UtilizatorResponse(u.getId(), u.getUsername(), u.getRol()))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UtilizatorResponse create(@Valid @RequestBody UtilizatorRequest request) {
        if (utilizatorRepository.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Utilizatorul exista deja: " + request.username());
        }
        Utilizator salvat = utilizatorRepository.save(Utilizator.builder()
                .username(request.username())
                .parolaHash(passwordEncoder.encode(request.parola()))
                .rol(request.rol())
                .build());
        return new UtilizatorResponse(salvat.getId(), salvat.getUsername(), salvat.getRol());
    }

    @PutMapping("/{id}/parola")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void schimbaParola(@PathVariable String id, @Valid @RequestBody ParolaRequest request) {
        Utilizator utilizator = gaseste(id);
        utilizator.setParolaHash(passwordEncoder.encode(request.parola()));
        utilizatorRepository.save(utilizator);
        auditService.log("RESETARE_PAROLA", "utilizator", id, utilizator.getUsername());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, Principal principal) {
        Utilizator utilizator = gaseste(id);
        if (utilizator.getUsername().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nu îți poți șterge propriul cont.");
        }
        if (utilizator.getRol() == Rol.ADMIN && utilizatorRepository.countByRol(Rol.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Nu poți șterge ultimul cont ADMIN.");
        }
        utilizatorRepository.deleteById(id);
        auditService.log("STERGERE", "utilizator", id,
                utilizator.getUsername() + ", rol=" + utilizator.getRol());
    }

    private Utilizator gaseste(String id) {
        return utilizatorRepository.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Utilizatorul nu există: " + id));
    }
}
