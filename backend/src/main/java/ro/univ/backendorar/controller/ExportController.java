package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.ExportRezultat;
import ro.univ.backendorar.dto.OrarResponse;
import ro.univ.backendorar.service.CsvExporter;
import ro.univ.backendorar.service.ExportProgramatService;
import ro.univ.backendorar.service.OrarService;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(name = "Import/Export")
@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class ExportController {

    private final OrarService orarService;
    private final CsvExporter csvExporter;
    private final ExportProgramatService exportProgramat;

    @Operation(summary = "Exportă orarul în JSON sau CSV",
            description = "Acceptă aceleași filtre ca GET /api/orar. format = json (implicit) sau csv.")
    @GetMapping("/orar")
    public ResponseEntity<?> exportOrar(
            @RequestParam(defaultValue = "json") String format,
            @RequestParam(required = false) Integer an,
            @RequestParam(required = false) String ciclu,
            @RequestParam(required = false) String grupa,
            @RequestParam(required = false) String profesor,
            @RequestParam(required = false) String zi,
            @RequestParam(required = false) String anUniversitar) {

        List<OrarResponse> date = orarService.search(an, ciclu, grupa, profesor, zi, anUniversitar);

        return switch (format.toLowerCase()) {
            case "json" -> ResponseEntity.ok(date);
            case "csv" -> ResponseEntity.ok()
                    .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"orar.csv\"")
                    .body(csvExporter.toCsv(date));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Format necunoscut: " + format + ". Folosește json sau csv.");
        };
    }

    @Operation(summary = "Ultimul export programat (instantaneu salvat în fișier)",
            description = "Întoarce fișierul generat la ultima rulare a exportului. "
                    + "Util pentru sincronizare fără interogări în baza de date. format = json sau csv.")
    @GetMapping("/ultimul")
    public ResponseEntity<byte[]> ultimul(@RequestParam(defaultValue = "json") String format) {
        String f = format.toLowerCase();
        if (!f.equals("json") && !f.equals("csv")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Format necunoscut: " + format + ". Folosește json sau csv.");
        }
        byte[] continut = exportProgramat.citesteUltimul(f).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nu există încă niciun export. Rulează POST /api/export/ruleaza."));

        MediaType tip = f.equals("json")
                ? MediaType.APPLICATION_JSON
                : new MediaType("text", "csv", StandardCharsets.UTF_8);
        return ResponseEntity.ok().contentType(tip).body(continut);
    }

    @Operation(summary = "Pornește exportul acum",
            description = "Scrie fișierele de export imediat, fără să aștepte programul cron. "
                    + "Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/ruleaza")
    public ExportRezultat ruleaza() {
        return exportProgramat.ruleaza();
    }
}
