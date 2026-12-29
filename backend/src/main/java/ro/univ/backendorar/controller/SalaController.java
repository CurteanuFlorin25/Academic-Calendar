package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.univ.backendorar.dto.SalaRequest;
import ro.univ.backendorar.model.Sala;
import ro.univ.backendorar.repository.SalaRepository;
import ro.univ.backendorar.service.NomenclatorService;

import java.util.List;

@Tag(name = "Săli", description = "Sălile de curs, seminar și laborator")
@RestController
@RequestMapping("/api/sali")
@RequiredArgsConstructor
public class SalaController {

    private final SalaRepository salaRepository;
    private final NomenclatorService service;

    @Operation(summary = "Listează sălile")
    @GetMapping
    public List<Sala> getAll() {
        return salaRepository.findAll();
    }

    @Operation(summary = "Adaugă o sală", description = "Cere rol ADMIN sau SECRETAR. Numele trebuie să fie unic.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Sala create(@Valid @RequestBody SalaRequest request) {
        return service.creeazaSala(request);
    }

    @Operation(summary = "Modifică o sală")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    public Sala update(@PathVariable String id, @Valid @RequestBody SalaRequest request) {
        return service.modificaSala(id, request);
    }

    @Operation(summary = "Șterge o sală", description = "Activitățile din orar care o folosesc trec pe \"Nedeterminat\".")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.stergeSala(id);
    }
}
