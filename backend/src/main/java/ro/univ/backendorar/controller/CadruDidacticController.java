package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.univ.backendorar.dto.CadruRequest;
import ro.univ.backendorar.model.CadruDidactic;
import ro.univ.backendorar.repository.CadruDidacticRepository;
import ro.univ.backendorar.service.NomenclatorService;

import java.util.List;

@Tag(name = "Cadre didactice", description = "Profesorii și celelalte cadre didactice")
@RestController
@RequestMapping("/api/cadre")
@RequiredArgsConstructor
public class CadruDidacticController {

    private final CadruDidacticRepository cadruRepository;
    private final NomenclatorService service;

    @Operation(summary = "Listează cadrele didactice")
    @GetMapping
    public List<CadruDidactic> getAll() {
        return cadruRepository.findAll();
    }

    @Operation(summary = "Adaugă un cadru didactic", description = "Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CadruDidactic create(@Valid @RequestBody CadruRequest request) {
        return service.creeazaCadru(request);
    }

    @Operation(summary = "Modifică un cadru didactic")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    public CadruDidactic update(@PathVariable String id, @Valid @RequestBody CadruRequest request) {
        return service.modificaCadru(id, request);
    }

    @Operation(summary = "Șterge un cadru didactic", description = "Activitățile din orar care o folosesc trec pe \"Nedeterminat\".")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.stergeCadru(id);
    }
}
