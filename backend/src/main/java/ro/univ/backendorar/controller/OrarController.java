package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.univ.backendorar.dto.OrarRequest;
import ro.univ.backendorar.dto.OrarResponse;
import ro.univ.backendorar.service.OrarService;
import java.util.List;

@Tag(name = "Orar", description = "Consultarea și administrarea intrărilor de orar")
@RestController
@RequestMapping("/api/orar")
@RequiredArgsConstructor
public class OrarController {

    private final OrarService orarService;

    @Operation(summary = "Listează orarul, cu filtre opționale",
            description = "Toți parametrii sunt opționali și se pot combina. "
                    + "Valorile pentru ciclu și zi se scriu ca în enum, de exemplu Licenta sau Marti.")
    @GetMapping
    public List<OrarResponse> getAll(
            @RequestParam(required = false) Integer an,
            @RequestParam(required = false) String ciclu,
            @RequestParam(required = false) String grupa,
            @RequestParam(required = false) String profesor,
            @RequestParam(required = false) String zi,
            @RequestParam(required = false) String anUniversitar) {
        return orarService.search(an, ciclu, grupa, profesor, zi, anUniversitar);
    }

    @Operation(summary = "Detalii pentru o intrare de orar")
    @GetMapping("/{id}")
    public OrarResponse getById(@PathVariable String id) {
        return orarService.findById(id);
    }

    @Operation(summary = "Creează o intrare de orar",
            description = "Verifică automat conflictele de sală, cadru didactic și grupă. "
                    + "Întoarce 409 dacă intervalul se suprapune. Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrarResponse create(@Valid @RequestBody OrarRequest request) {
        return orarService.create(request);
    }

    @Operation(summary = "Modifică o intrare de orar",
            description = "Aceleași validări ca la creare. Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    public OrarResponse update(@PathVariable String id, @Valid @RequestBody OrarRequest request) {
        return orarService.update(id, request);
    }

    @Operation(summary = "Șterge o intrare de orar",
            description = "Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        orarService.delete(id);
    }
}
