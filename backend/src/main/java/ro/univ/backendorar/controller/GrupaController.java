package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.univ.backendorar.dto.GrupaRequest;
import ro.univ.backendorar.model.Grupa;
import ro.univ.backendorar.repository.GrupaRepository;
import ro.univ.backendorar.service.NomenclatorService;

import java.util.List;

@Tag(name = "Grupe", description = "Grupele de studenți")
@RestController
@RequestMapping("/api/grupe")
@RequiredArgsConstructor
public class GrupaController {

    private final GrupaRepository grupaRepository;
    private final NomenclatorService service;

    @Operation(summary = "Listează grupele")
    @GetMapping
    public List<Grupa> getAll() {
        return grupaRepository.findAll();
    }

    @Operation(summary = "Adaugă o grupă", description = "Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Grupa create(@Valid @RequestBody GrupaRequest request) {
        return service.creeazaGrupa(request);
    }

    @Operation(summary = "Modifică o grupă")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    public Grupa update(@PathVariable String id, @Valid @RequestBody GrupaRequest request) {
        return service.modificaGrupa(id, request);
    }

    @Operation(summary = "Șterge o grupă", description = "Activitățile din orar care o folosesc trec pe \"Nedeterminat\".")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.stergeGrupa(id);
    }
}
