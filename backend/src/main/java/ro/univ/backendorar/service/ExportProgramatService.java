package ro.univ.backendorar.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import ro.univ.backendorar.dto.ExportRezultat;
import ro.univ.backendorar.dto.OrarResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportProgramatService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final OrarService orarService;
    private final CsvExporter csvExporter;
    private final AuditService auditService;

    private final JsonMapper mapper = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    @Value("${app.export.director:exports}")
    private String director;

    @Value("${app.export.pastreaza:7}")
    private int pastreaza;

    /** Rulează automat după programul din app.export.cron. Valoarea "-" dezactivează programarea. */
    @Scheduled(cron = "${app.export.cron:0 0 3 * * *}", zone = "${app.export.zona:Europe/Bucharest}")
    public void programat() {
        try {
            ExportRezultat r = ruleaza();
            log.info("EXPORT programat finalizat: {} intrări", r.intrari());
        } catch (Exception e) {
            log.error("EXPORT programat a eșuat", e);
        }
    }

    /** Un singur export pe rând, ca două rulări simultane să nu se calce pe fișiere. */
    public synchronized ExportRezultat ruleaza() {
        List<OrarResponse> date = orarService.findAll();
        String json = mapper.writeValueAsString(date);
        String csv = csvExporter.toCsv(date);
        String stamp = LocalDateTime.now().format(STAMP);

        try {
            Path dir = Paths.get(director).toAbsolutePath();
            Files.createDirectories(dir);

            List<String> fisiere = new ArrayList<>();
            fisiere.add(scrie(dir, "orar-latest.json", json));
            fisiere.add(scrie(dir, "orar-" + stamp + ".json", json));
            fisiere.add(scrie(dir, "orar-latest.csv", csv));
            fisiere.add(scrie(dir, "orar-" + stamp + ".csv", csv));

            curata(dir, "json");
            curata(dir, "csv");

            auditService.log("EXPORT", "orar", null,
                    "intrari=" + date.size() + " director=" + dir);
            return new ExportRezultat(Instant.now(), date.size(), fisiere);
        } catch (IOException e) {
            throw new UncheckedIOException("Exportul nu a putut scrie fișierele.", e);
        }
    }

    /** Conținutul ultimului export, dacă există. */
    public Optional<byte[]> citesteUltimul(String extensie) {
        Path fisier = Paths.get(director).toAbsolutePath().resolve("orar-latest." + extensie);
        if (!Files.isRegularFile(fisier)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(fisier));
        } catch (IOException e) {
            throw new UncheckedIOException("Fișierul de export nu poate fi citit.", e);
        }
    }

    private String scrie(Path dir, String nume, String continut) throws IOException {
        Path tmp = Files.createTempFile(dir, "orar-", ".tmp");
        Path tinta = dir.resolve(nume);
        try {
            Files.write(tmp, continut.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(tmp, tinta, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, tinta, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
        return nume;
    }

    /** Păstrează doar ultimele N copii datate; orar-latest nu se atinge. */
    private void curata(Path dir, String extensie) throws IOException {
        String tipar = "orar-\\d{8}-\\d{6}\\." + extensie;
        List<Path> datate;
        try (Stream<Path> s = Files.list(dir)) {
            datate = s.filter(p -> p.getFileName().toString().matches(tipar))
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                    .toList();
        }
        for (int i = Math.max(pastreaza, 1); i < datate.size(); i++) {
            Files.deleteIfExists(datate.get(i));
        }
    }
}
