package ro.univ.backendorar.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import ro.univ.backendorar.dto.ImportRezultat;
import ro.univ.backendorar.dto.SeedData;
import ro.univ.backendorar.model.CadruDidactic;
import ro.univ.backendorar.model.CicluStudii;
import ro.univ.backendorar.model.Disciplina;
import ro.univ.backendorar.model.Grupa;
import ro.univ.backendorar.model.Sala;
import ro.univ.backendorar.model.TipActivitate;
import ro.univ.backendorar.repository.CadruDidacticRepository;
import ro.univ.backendorar.repository.DisciplinaRepository;
import ro.univ.backendorar.repository.GrupaRepository;
import ro.univ.backendorar.repository.SalaRepository;
import ro.univ.backendorar.service.ImportService;

import java.io.InputStream;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedRunner implements CommandLineRunner {

    private final SalaRepository salaRepository;
    private final GrupaRepository grupaRepository;
    private final CadruDidacticRepository cadruRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final ImportService importService;

    @Value("${app.seed.fisier:seed/orar-seed.json}")
    private String fisier;

    @Override
    public void run(String... args) {
        SeedData date = citeste();
        if (date == null) {
            return;
        }

        try {
            int sali = 0, grupe = 0, cadre = 0, discipline = 0;

            for (SeedData.SalaSeed s : nvl(date.sali())) {
                if (salaRepository.findFirstByNumeSala(s.numeSala()).isEmpty()) {
                    salaRepository.save(Sala.builder()
                            .numeSala(s.numeSala())
                            .capacitate(s.capacitate() == null ? 0 : s.capacitate())
                            .cladire(s.cladire())
                            .build());
                    sali++;
                }
            }

            for (SeedData.GrupaSeed g : nvl(date.grupe())) {
                CicluStudii ciclu = ImportService.parseEnum(CicluStudii.values(),
                        g.cicluStudii(), CicluStudii::getEticheta, "cicluStudii");
                if (grupaRepository.findFirstByCodGrupaAndAnStudiuAndCicluStudii(
                        g.codGrupa(), g.anStudiu(), ciclu).isEmpty()) {
                    grupaRepository.save(Grupa.builder()
                            .codGrupa(g.codGrupa()).anStudiu(g.anStudiu()).cicluStudii(ciclu).build());
                    grupe++;
                }
            }

            for (SeedData.CadruSeed c : nvl(date.cadre())) {
                if (cadruRepository.findFirstByNume(c.nume()).isEmpty()) {
                    cadruRepository.save(CadruDidactic.builder()
                            .nume(c.nume()).email(c.email())
                            .functie(c.functie()).departament(c.departament()).build());
                    cadre++;
                }
            }

            for (SeedData.DisciplinaSeed d : nvl(date.discipline())) {
                TipActivitate tip = ImportService.parseEnum(TipActivitate.values(),
                        d.tip(), TipActivitate::getEticheta, "tip");
                CicluStudii ciclu = ImportService.parseEnum(CicluStudii.values(),
                        d.cicluStudii(), CicluStudii::getEticheta, "cicluStudii");
                if (disciplinaRepository.findFirstByNumeAndTipAndCicluStudii(
                        d.nume(), tip, ciclu).isEmpty()) {
                    disciplinaRepository.save(Disciplina.builder()
                            .nume(d.nume()).tip(tip).departament(d.departament()).cicluStudii(ciclu).build());
                    discipline++;
                }
            }

            log.info("SEED nomenclatoare adaugate: sali={} grupe={} cadre={} discipline={}",
                    sali, grupe, cadre, discipline);

            if (!nvl(date.orar()).isEmpty()) {
                ImportRezultat r = importService.importa(date.orar(), false);
                log.info("SEED orar: total={} importate={} omise={} respinse={}",
                        r.total(), r.importate(), r.omise(), r.respinse());
                r.erori().forEach(e ->
                        log.warn("SEED orar rand {}: {}", e.rand(), e.mesaj()));
            }
        } catch (IllegalArgumentException e) {
            log.error("SEED întrerupt, fișier invalid: {}", e.getMessage());
        }
    }

    private SeedData citeste() {
        ClassPathResource resursa = new ClassPathResource(fisier);
        if (!resursa.exists()) {
            log.warn("SEED: fișierul '{}' nu există, seed-ul este sărit.", fisier);
            return null;
        }
        try (InputStream in = resursa.getInputStream()) {
            return JsonMapper.builder().build().readValue(in, SeedData.class);
        } catch (Exception e) {
            log.error("SEED: fișierul '{}' nu poate fi citit: {}", fisier, e.getMessage());
            return null;
        }
    }

    private static <T> List<T> nvl(List<T> lista) {
        return lista == null ? List.of() : lista;
    }
}
