package ro.univ.backendorar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.OrarRequest;
import ro.univ.backendorar.dto.OrarResponse;
import ro.univ.backendorar.model.CadruDidactic;
import ro.univ.backendorar.model.Disciplina;
import ro.univ.backendorar.model.Grupa;
import ro.univ.backendorar.model.Orar;
import ro.univ.backendorar.model.Sala;
import ro.univ.backendorar.repository.CadruDidacticRepository;
import ro.univ.backendorar.repository.DisciplinaRepository;
import ro.univ.backendorar.repository.GrupaRepository;
import ro.univ.backendorar.repository.OrarRepository;
import ro.univ.backendorar.repository.SalaRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrarService {

    /** Numele care ține locul unei săli, grupe, discipline sau al unui cadru didactic șters. */
    public static final String NEDETERMINAT = "Nedeterminat";

    private final OrarRepository orarRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final GrupaRepository grupaRepository;
    private final SalaRepository salaRepository;
    private final CadruDidacticRepository cadruRepository;

    public List<OrarResponse> findAll() {
        return toResponses(orarRepository.findAll());
    }

    public List<OrarResponse> search(Integer an, String ciclu, String grupa,
                                     String profesor, String zi, String anUniversitar) {

        final Set<String> grupaIds = (an != null || ciclu != null || grupa != null)
                ? grupaRepository.findAll().stream()
                .filter(g -> an == null || g.getAnStudiu() == an)
                .filter(g -> ciclu == null || (g.getCicluStudii() != null
                        && g.getCicluStudii().name().equalsIgnoreCase(ciclu)))
                .filter(g -> grupa == null || g.getCodGrupa().equalsIgnoreCase(grupa))
                .map(Grupa::getId)
                .collect(Collectors.toSet())
                : null;

        final Set<String> cadruIds = (profesor != null)
                ? cadruRepository.findAll().stream()
                .filter(c -> c.getNume().toLowerCase().contains(profesor.toLowerCase()))
                .map(CadruDidactic::getId)
                .collect(Collectors.toSet())
                : null;

        List<Orar> filtrate = orarRepository.findAll().stream()
                .filter(o -> grupaIds == null || grupaIds.contains(o.getGrupaId()))
                .filter(o -> cadruIds == null || cadruIds.contains(o.getCadruId()))
                .filter(o -> zi == null || o.getZi().name().equalsIgnoreCase(zi))
                .filter(o -> anUniversitar == null || anUniversitar.equals(o.getAnUniversitar()))
                .toList();

        return toResponses(filtrate);
    }

    public OrarResponse findById(String id) {
        Orar orar = orarRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Intrarea de orar nu exista: " + id));
        return toResponses(List.of(orar)).get(0);
    }

    private List<OrarResponse> toResponses(List<Orar> intrari) {
        Map<String, Disciplina> discipline = disciplinaRepository
                .findAllById(ids(intrari, Orar::getDisciplinaId)).stream()
                .collect(Collectors.toMap(Disciplina::getId, Function.identity()));
        Map<String, Grupa> grupe = grupaRepository
                .findAllById(ids(intrari, Orar::getGrupaId)).stream()
                .collect(Collectors.toMap(Grupa::getId, Function.identity()));
        Map<String, Sala> sali = salaRepository
                .findAllById(ids(intrari, Orar::getSalaId)).stream()
                .collect(Collectors.toMap(Sala::getId, Function.identity()));
        Map<String, CadruDidactic> cadre = cadruRepository
                .findAllById(ids(intrari, Orar::getCadruId)).stream()
                .collect(Collectors.toMap(CadruDidactic::getId, Function.identity()));

        return intrari.stream().map(o -> {
            Disciplina d = discipline.get(o.getDisciplinaId());
            Grupa g = grupe.get(o.getGrupaId());
            Sala s = sali.get(o.getSalaId());
            CadruDidactic c = cadre.get(o.getCadruId());

            return new OrarResponse(
                    o.getId(),
                    d != null ? d.getNume() : NEDETERMINAT,
                    d != null ? d.getTip().getEticheta() : null,
                    d != null ? d.getCicluStudii().getEticheta() : null,
                    g != null ? g.getAnStudiu() : 0,
                    g != null ? g.getCodGrupa() : NEDETERMINAT,
                    s != null ? s.getNumeSala() : NEDETERMINAT,
                    c != null ? c.getNume() : NEDETERMINAT,
                    o.getZi().getEticheta(),
                    o.getOraInceput() + " - " + o.getOraSfarsit(),
                    o.getAnUniversitar()
            );
        }).toList();
    }

    private Set<String> ids(List<Orar> intrari, Function<Orar, String> extractor) {
        return intrari.stream().map(extractor).collect(Collectors.toSet());
    }

    public OrarResponse create(OrarRequest req) {
        validate(req, null);
        Orar salvat = orarRepository.save(toEntity(new Orar(), req));
        auditService.log("CREARE", "orar", salvat.getId(), descriere(req));
        return toResponses(List.of(salvat)).get(0);
    }

    public OrarResponse update(String id, OrarRequest req) {
        Orar existent = orarRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Intrarea de orar nu exista: " + id));
        String inainte = descriere(existent);
        validate(req, id);
        Orar salvat = orarRepository.save(toEntity(existent, req));
        auditService.log("MODIFICARE", "orar", salvat.getId(),
                "inainte: [" + inainte + "] dupa: [" + descriere(req) + "]");
        return toResponses(List.of(salvat)).get(0);
    }

    public void delete(String id) {
        Orar existent = orarRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Intrarea de orar nu exista: " + id));
        orarRepository.deleteById(id);
        auditService.log("STERGERE", "orar", id, descriere(existent));
    }

    private String descriere(OrarRequest r) {
        return r.zi() + " " + r.oraInceput() + "-" + r.oraSfarsit() + " " + r.anUniversitar()
                + " (disciplina=" + r.disciplinaId() + ", grupa=" + r.grupaId()
                + ", sala=" + r.salaId() + ", cadru=" + r.cadruId() + ")";
    }

    private String descriere(Orar o) {
        return o.getZi() + " " + o.getOraInceput() + "-" + o.getOraSfarsit() + " " + o.getAnUniversitar()
                + " (disciplina=" + o.getDisciplinaId() + ", grupa=" + o.getGrupaId()
                + ", sala=" + o.getSalaId() + ", cadru=" + o.getCadruId() + ")";
    }

    private Orar toEntity(Orar orar, OrarRequest req) {
        orar.setDisciplinaId(req.disciplinaId());
        orar.setGrupaId(req.grupaId());
        orar.setSalaId(req.salaId());
        orar.setCadruId(req.cadruId());
        orar.setZi(req.zi());
        orar.setOraInceput(req.oraInceput());
        orar.setOraSfarsit(req.oraSfarsit());
        orar.setAnUniversitar(req.anUniversitar());
        return orar;
    }

    private void validate(OrarRequest req, String idCurent) {
        if (!req.oraInceput().isBefore(req.oraSfarsit())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ora de inceput trebuie sa fie inainte de ora de sfarsit.");
        }
        if (!disciplinaRepository.existsById(req.disciplinaId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Disciplina nu exista: " + req.disciplinaId());
        }
        if (!grupaRepository.existsById(req.grupaId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Grupa nu exista: " + req.grupaId());
        }
        if (!salaRepository.existsById(req.salaId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sala nu exista: " + req.salaId());
        }
        if (!cadruRepository.existsById(req.cadruId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cadrul didactic nu exista: " + req.cadruId());
        }

        // Ce este nedeterminat nu poate fi "ocupat", deci nu intra in verificarea de suprapuneri.
        boolean salaReala = salaRepository.findById(req.salaId())
                .filter(s -> !NEDETERMINAT.equals(s.getNumeSala())).isPresent();
        boolean cadruReal = cadruRepository.findById(req.cadruId())
                .filter(c -> !NEDETERMINAT.equals(c.getNume())).isPresent();
        boolean grupaReala = grupaRepository.findById(req.grupaId())
                .filter(g -> !NEDETERMINAT.equals(g.getCodGrupa())).isPresent();

        for (Orar alta : orarRepository.findByZiAndAnUniversitar(req.zi(), req.anUniversitar())) {
            if (alta.getId().equals(idCurent)) continue; // la PUT nu ne ciocnim cu noi insine

            boolean suprapunere = req.oraInceput().isBefore(alta.getOraSfarsit())
                    && alta.getOraInceput().isBefore(req.oraSfarsit());
            if (!suprapunere) continue;

            if (salaReala && req.salaId().equals(alta.getSalaId())) {
                throw conflict("Sala este deja ocupata in acest interval.");
            }
            if (cadruReal && req.cadruId().equals(alta.getCadruId())) {
                throw conflict("Cadrul didactic are deja o activitate in acest interval.");
            }
            if (grupaReala && req.grupaId().equals(alta.getGrupaId())) {
                throw conflict("Grupa are deja o activitate in acest interval.");
            }
        }
    }

    private ResponseStatusException conflict(String mesaj) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mesaj);
    }

    private final AuditService auditService;
}
