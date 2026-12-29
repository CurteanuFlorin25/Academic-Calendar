package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.univ.backendorar.dto.DisciplinaRequest;
import ro.univ.backendorar.model.Disciplina;
import ro.univ.backendorar.repository.DisciplinaRepository;
import ro.univ.backendorar.service.NomenclatorService;

import java.util.List;

@Tag(name = "Discipline", description = "Disciplinele (curs, seminar sau laborator)")
@RestController
@RequestMapping("/api/discipline")
@RequiredArgsConstructor
public class DisciplinaController {

    private final DisciplinaRepository disciplinaRepository;
    private final NomenclatorService service;

    @Operation(summary = "Listează disciplinele")
    @GetMapping
    public List<Disciplina> getAll() {
        return disciplinaRepository.findAll();
    }

    @Operation(summary = "Adaugă o disciplină", description = "Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Disciplina create(@Valid @RequestBody DisciplinaRequest request) {
        return service.creeazaDisciplina(request);
    }

    @Operation(summary = "Modifică o disciplină")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    public Disciplina update(@PathVariable String id, @Valid @RequestBody DisciplinaRequest request) {
        return service.modificaDisciplina(id, request);
    }

    @Operation(summary = "Șterge o disciplină", description = "Activitățile din orar care o folosesc trec pe \"Nedeterminat\".")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.stergeDisciplina(id);
    }
}
