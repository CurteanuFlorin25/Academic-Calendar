package ro.univ.backendorar.service;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.ImportRezultat;
import ro.univ.backendorar.dto.ImportRezultat.RandEroare;
import ro.univ.backendorar.dto.OrarImportRow;
import ro.univ.backendorar.dto.OrarRequest;
import ro.univ.backendorar.model.CadruDidactic;
import ro.univ.backendorar.model.CicluStudii;
import ro.univ.backendorar.model.Disciplina;
import ro.univ.backendorar.model.Grupa;
import ro.univ.backendorar.model.Sala;
import ro.univ.backendorar.model.TipActivitate;
import ro.univ.backendorar.model.Zi;
import ro.univ.backendorar.repository.CadruDidacticRepository;
import ro.univ.backendorar.repository.DisciplinaRepository;
import ro.univ.backendorar.repository.GrupaRepository;
import ro.univ.backendorar.repository.OrarRepository;
import ro.univ.backendorar.repository.SalaRepository;
import java.text.Normalizer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ImportService {

    private static final int MAX_RANDURI = 1000;
    private static final Pattern INTERVAL =
            Pattern.compile("^\\s*(\\d{1,2}:\\d{2})\\s*-\\s*(\\d{1,2}:\\d{2})\\s*$");
    private static final DateTimeFormatter ORA = DateTimeFormatter.ofPattern("H:mm");

    private final OrarService orarService;
    private final OrarRepository orarRepository;
    private final SalaRepository salaRepository;
    private final GrupaRepository grupaRepository;
    private final CadruDidacticRepository cadruRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final Validator validator;

    public ImportRezultat importa(List<OrarImportRow> randuri, boolean creeazaLipsa) {
        if (randuri == null || randuri.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Lista de import este goală.");
        }
        if (randuri.size() > MAX_RANDURI) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Maximum " + MAX_RANDURI + " de rânduri la un import.");
        }

        List<RandEroare> erori = new ArrayList<>();
        int importate = 0;
        int omise = 0;

        for (int i = 0; i < randuri.size(); i++) {
            int rand = i + 1;
            try {
                OrarImportRow r = randuri.get(i);
                if (r == null) {
                    throw new IllegalArgumentException("Rând gol.");
                }
                valideaza(r);
                OrarRequest req = construieste(r, creeazaLipsa);

                if (existaDeja(req)) {
                    omise++;
                    continue;
                }
                orarService.create(req);
                importate++;
            } catch (ResponseStatusException e) {
                erori.add(new RandEroare(rand, e.getReason()));
            } catch (IllegalArgumentException e) {
                erori.add(new RandEroare(rand, e.getMessage()));
            }
        }
        return new ImportRezultat(randuri.size(), importate, omise, erori.size(), erori);
    }

    private void valideaza(OrarImportRow r) {
        List<String> probleme = validator.validate(r).stream()
                .map((ConstraintViolation<OrarImportRow> v) ->
                        v.getPropertyPath() + ": " + v.getMessage())
                .sorted()
                .collect(Collectors.toList());
        if (!probleme.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", probleme));
        }
    }

    private OrarRequest construieste(OrarImportRow r, boolean creeaza) {
        Zi zi = parseEnum(Zi.values(), r.zi(), Zi::getEticheta, "zi");
        TipActivitate tip = parseEnum(TipActivitate.values(), r.tip(),
                TipActivitate::getEticheta, "tip");
        CicluStudii ciclu = parseEnum(CicluStudii.values(), r.cicluStudii(),
                CicluStudii::getEticheta, "cicluStudii");

        Matcher m = INTERVAL.matcher(r.interval());
        if (!m.matches()) {
            throw new IllegalArgumentException(
                    "Interval invalid: '" + r.interval() + "'. Format așteptat: 10:00 - 12:00");
        }
        LocalTime inceput;
        LocalTime sfarsit;
        try {
            inceput = LocalTime.parse(m.group(1), ORA);
            sfarsit = LocalTime.parse(m.group(2), ORA);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Oră invalidă în intervalul: " + r.interval());
        }

        final String numeSala = r.sala().trim();
        final String numeCadru = r.cadruDidactic().trim();
        final String numeDisciplina = r.disciplina().trim();
        final String codGrupa = r.grupa().trim();
        final int anStudiu = r.anStudiu();

        Sala sala = salaRepository.findFirstByNumeSala(numeSala).orElseGet(() -> {
            if (!creeaza) throw new IllegalArgumentException("Sala necunoscută: " + numeSala);
            return salaRepository.save(Sala.builder()
                    .numeSala(numeSala).capacitate(0).build());
        });

        Grupa grupa = grupaRepository
                .findFirstByCodGrupaAndAnStudiuAndCicluStudii(codGrupa, anStudiu, ciclu)
                .orElseGet(() -> {
                    if (!creeaza) throw new IllegalArgumentException(
                            "Grupa necunoscută: " + codGrupa + " (anul " + anStudiu + ")");
                    return grupaRepository.save(Grupa.builder()
                            .codGrupa(codGrupa).anStudiu(anStudiu).cicluStudii(ciclu).build());
                });

        CadruDidactic cadru = cadruRepository.findFirstByNume(numeCadru).orElseGet(() -> {
            if (!creeaza) throw new IllegalArgumentException(
                    "Cadru didactic necunoscut: " + numeCadru);
            return cadruRepository.save(CadruDidactic.builder().nume(numeCadru).build());
        });

        Disciplina disciplina = disciplinaRepository
                .findFirstByNumeAndTipAndCicluStudii(numeDisciplina, tip, ciclu)
                .orElseGet(() -> {
                    if (!creeaza) throw new IllegalArgumentException(
                            "Disciplină necunoscută: " + numeDisciplina);
                    return disciplinaRepository.save(Disciplina.builder()
                            .nume(numeDisciplina).tip(tip).cicluStudii(ciclu).build());
                });

        return new OrarRequest(disciplina.getId(), grupa.getId(), sala.getId(), cadru.getId(),
                zi, inceput, sfarsit, r.anUniversitar());
    }

    private boolean existaDeja(OrarRequest req) {
        return orarRepository.findByZiAndAnUniversitar(req.zi(), req.anUniversitar())
                .stream()
                .anyMatch(o -> o.getDisciplinaId().equals(req.disciplinaId())
                        && o.getGrupaId().equals(req.grupaId())
                        && o.getSalaId().equals(req.salaId())
                        && o.getCadruId().equals(req.cadruId())
                        && o.getOraInceput().equals(req.oraInceput())
                        && o.getOraSfarsit().equals(req.oraSfarsit()));
    }

    public static <E extends Enum<E>> E parseEnum(E[] valori, String text,
                                                   Function<E, String> eticheta, String camp) {
        String cautat = normalizeaza(text);
        for (E v : valori) {
            if (normalizeaza(v.name()).equals(cautat)
                    || normalizeaza(eticheta.apply(v)).equals(cautat)) {
                return v;
            }
        }
        throw new IllegalArgumentException("Valoare necunoscută la '" + camp + "': " + text);
    }

    private static String normalizeaza(String s) {
        return Normalizer.normalize(s.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase();
    }
}
