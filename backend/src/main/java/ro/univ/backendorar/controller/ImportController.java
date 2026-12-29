package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.ImportRezultat;
import ro.univ.backendorar.dto.OrarImportRow;
import ro.univ.backendorar.service.CsvOrarParser;
import ro.univ.backendorar.service.ImportService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(name = "Import/Export", description = "Import și export de orar în JSON și CSV")
@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;
    private final CsvOrarParser csvParser;

    @Operation(summary = "Importă orar din JSON",
            description = "Primește o listă de rânduri cu nume (nu id-uri). Rândurile valide se salvează, "
                    + "cele greșite sunt raportate cu numărul rândului. Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/orar")
    public ImportRezultat importOrar(
            @RequestBody List<OrarImportRow> randuri,
            @RequestParam(defaultValue = "true") boolean creeazaLipsa) {
        return importService.importa(randuri, creeazaLipsa);
    }

    @Operation(summary = "Importă orar din CSV",
            description = "Fișier UTF-8, separator ; sau ,. Antet obligatoriu cu coloanele: disciplina, tip, "
                    + "cicluStudii, anStudiu, grupa, sala, cadruDidactic, zi, interval, anUniversitar. "
                    + "Un fișier exportat de /api/export/orar?format=csv se poate reimporta. "
                    + "Cere rol ADMIN sau SECRETAR.")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping(value = "/orar/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportRezultat importCsv(
            @RequestParam("fisier") MultipartFile fisier,
            @RequestParam(defaultValue = "true") boolean creeazaLipsa) {
        if (fisier.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fișierul trimis este gol.");
        }
        String continut;
        try {
            continut = new String(fisier.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fișierul nu poate fi citit.");
        }
        return importService.importa(csvParser.parse(continut), creeazaLipsa);
    }
}
