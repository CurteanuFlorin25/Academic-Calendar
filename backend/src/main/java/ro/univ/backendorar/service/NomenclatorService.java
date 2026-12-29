package ro.univ.backendorar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.CadruRequest;
import ro.univ.backendorar.dto.DisciplinaRequest;
import ro.univ.backendorar.dto.GrupaRequest;
import ro.univ.backendorar.dto.SalaRequest;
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
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import static ro.univ.backendorar.service.OrarService.NEDETERMINAT;

@Service
@RequiredArgsConstructor
public class NomenclatorService {

    private final SalaRepository salaRepository;
    private final GrupaRepository grupaRepository;
    private final CadruDidacticRepository cadruRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final OrarRepository orarRepository;
    private final AuditService auditService;

    // ---------- SALI ----------

    public Sala creeazaSala(SalaRequest r) {
        verificaSala(r, null);
        Sala sala = new Sala();
        aplica(sala, r);
        Sala salvata = salaRepository.save(sala);
        auditService.log("CREARE", "sala", salvata.getId(), descriere(salvata));
        return salvata;
    }

    public Sala modificaSala(String id, SalaRequest r) {
        Sala sala = gaseste(salaRepository, id, "Sala");
        refuzaNedeterminat(sala.getNumeSala());
        verificaSala(r, id);
        String inainte = descriere(sala);
        aplica(sala, r);
        sala = salaRepository.save(sala);
        auditService.log("MODIFICARE", "sala", id,
                "inainte: [" + inainte + "] dupa: [" + descriere(sala) + "]");
        return sala;
    }

    public void stergeSala(String id) {
        Sala sala = gaseste(salaRepository, id, "Sala");
        int mutate = treceNedeterminat(orarRepository.findBySalaId(id), sala.getNumeSala(),
                () -> salaRepository.findFirstByNumeSala(NEDETERMINAT)
                        .orElseGet(() -> salaRepository.save(Sala.builder()
                                .numeSala(NEDETERMINAT).build()))
                        .getId(),
                Orar::setSalaId);
        salaRepository.deleteById(id);
        auditService.log("STERGERE", "sala", id, descriere(sala) + detaliiMutate(mutate));
    }

    private void verificaSala(SalaRequest r, String idCurent) {
        salaRepository.findFirstByNumeSala(r.numeSala().trim())
                .filter(s -> !s.getId().equals(idCurent))
                .ifPresent(s -> {
                    throw conflict("Exista deja o sala cu numele: " + r.numeSala().trim());
                });
    }

    private void aplica(Sala s, SalaRequest r) {
        s.setNumeSala(r.numeSala().trim());
        s.setCapacitate(r.capacitate());
        s.setCladire(curat(r.cladire()));
    }

    private String descriere(Sala s) {
        return s.getNumeSala() + ", capacitate=" + s.getCapacitate() + ", cladire=" + s.getCladire();
    }

    // ---------- GRUPE ----------

    public Grupa creeazaGrupa(GrupaRequest r) {
        verificaGrupa(r, null);
        Grupa salvata = grupaRepository.save(Grupa.builder()
                .codGrupa(r.codGrupa().trim())
                .anStudiu(r.anStudiu())
                .cicluStudii(r.cicluStudii())
                .build());
        auditService.log("CREARE", "grupa", salvata.getId(), descriere(salvata));
        return salvata;
    }

    public Grupa modificaGrupa(String id, GrupaRequest r) {
        Grupa grupa = gaseste(grupaRepository, id, "Grupa");
        refuzaNedeterminat(grupa.getCodGrupa());
        verificaGrupa(r, id);
        String inainte = descriere(grupa);
        grupa.setCodGrupa(r.codGrupa().trim());
        grupa.setAnStudiu(r.anStudiu());
        grupa.setCicluStudii(r.cicluStudii());
        grupa = grupaRepository.save(grupa);
        auditService.log("MODIFICARE", "grupa", id,
                "inainte: [" + inainte + "] dupa: [" + descriere(grupa) + "]");
        return grupa;
    }

    public void stergeGrupa(String id) {
        Grupa grupa = gaseste(grupaRepository, id, "Grupa");
        int mutate = treceNedeterminat(orarRepository.findByGrupaId(id), grupa.getCodGrupa(),
                () -> grupaRepository.findFirstByCodGrupaAndAnStudiuAndCicluStudii(
                                NEDETERMINAT, grupa.getAnStudiu(), grupa.getCicluStudii())
                        .orElseGet(() -> grupaRepository.save(Grupa.builder()
                                .codGrupa(NEDETERMINAT)
                                .anStudiu(grupa.getAnStudiu())
                                .cicluStudii(grupa.getCicluStudii()).build()))
                        .getId(),
                Orar::setGrupaId);
        grupaRepository.deleteById(id);
        auditService.log("STERGERE", "grupa", id, descriere(grupa) + detaliiMutate(mutate));
    }

    private void verificaGrupa(GrupaRequest r, String idCurent) {
        grupaRepository
                .findFirstByCodGrupaAndAnStudiuAndCicluStudii(
                        r.codGrupa().trim(), r.anStudiu(), r.cicluStudii())
                .filter(g -> !g.getId().equals(idCurent))
                .ifPresent(g -> {
                    throw conflict("Exista deja grupa " + r.codGrupa().trim()
                            + " pentru anul " + r.anStudiu() + ", " + r.cicluStudii());
                });
    }

    private String descriere(Grupa g) {
        return g.getCodGrupa() + ", an=" + g.getAnStudiu() + ", ciclu=" + g.getCicluStudii();
    }

    // ---------- CADRE DIDACTICE ----------

    public CadruDidactic creeazaCadru(CadruRequest r) {
        verificaCadru(r, null);
        CadruDidactic salvat = cadruRepository.save(CadruDidactic.builder()
                .nume(r.nume().trim())
                .email(curat(r.email()))
                .functie(curat(r.functie()))
                .departament(curat(r.departament()))
                .build());
        auditService.log("CREARE", "cadru", salvat.getId(), descriere(salvat));
        return salvat;
    }

    public CadruDidactic modificaCadru(String id, CadruRequest r) {
        CadruDidactic cadru = gaseste(cadruRepository, id, "Cadrul didactic");
        refuzaNedeterminat(cadru.getNume());
        verificaCadru(r, id);
        String inainte = descriere(cadru);
        cadru.setNume(r.nume().trim());
        cadru.setEmail(curat(r.email()));
        cadru.setFunctie(curat(r.functie()));
        cadru.setDepartament(curat(r.departament()));
        cadru = cadruRepository.save(cadru);
        auditService.log("MODIFICARE", "cadru", id,
                "inainte: [" + inainte + "] dupa: [" + descriere(cadru) + "]");
        return cadru;
    }

    public void stergeCadru(String id) {
        CadruDidactic cadru = gaseste(cadruRepository, id, "Cadrul didactic");
        int mutate = treceNedeterminat(orarRepository.findByCadruId(id), cadru.getNume(),
                () -> cadruRepository.findFirstByNume(NEDETERMINAT)
                        .orElseGet(() -> cadruRepository.save(CadruDidactic.builder()
                                .nume(NEDETERMINAT).build()))
                        .getId(),
                Orar::setCadruId);
        cadruRepository.deleteById(id);
        auditService.log("STERGERE", "cadru", id, descriere(cadru) + detaliiMutate(mutate));
    }

    private void verificaCadru(CadruRequest r, String idCurent) {
        cadruRepository.findFirstByNume(r.nume().trim())
                .filter(c -> !c.getId().equals(idCurent))
                .ifPresent(c -> {
                    throw conflict("Exista deja un cadru didactic cu numele: " + r.nume().trim());
                });
    }

    private String descriere(CadruDidactic c) {
        return c.getNume() + ", email=" + c.getEmail() + ", functie=" + c.getFunctie()
                + ", departament=" + c.getDepartament();
    }

    // ---------- DISCIPLINE ----------

    public Disciplina creeazaDisciplina(DisciplinaRequest r) {
        verificaDisciplina(r, null);
        Disciplina salvata = disciplinaRepository.save(Disciplina.builder()
                .nume(r.nume().trim())
                .tip(r.tip())
                .departament(curat(r.departament()))
                .cicluStudii(r.cicluStudii())
                .build());
        auditService.log("CREARE", "disciplina", salvata.getId(), descriere(salvata));
        return salvata;
    }

    public Disciplina modificaDisciplina(String id, DisciplinaRequest r) {
        Disciplina disciplina = gaseste(disciplinaRepository, id, "Disciplina");
        refuzaNedeterminat(disciplina.getNume());
        verificaDisciplina(r, id);
        String inainte = descriere(disciplina);
        disciplina.setNume(r.nume().trim());
        disciplina.setTip(r.tip());
        disciplina.setDepartament(curat(r.departament()));
        disciplina.setCicluStudii(r.cicluStudii());
        disciplina = disciplinaRepository.save(disciplina);
        auditService.log("MODIFICARE", "disciplina", id,
                "inainte: [" + inainte + "] dupa: [" + descriere(disciplina) + "]");
        return disciplina;
    }

    public void stergeDisciplina(String id) {
        Disciplina disciplina = gaseste(disciplinaRepository, id, "Disciplina");
        int mutate = treceNedeterminat(orarRepository.findByDisciplinaId(id), disciplina.getNume(),
                () -> disciplinaRepository.findFirstByNumeAndTipAndCicluStudii(
                                NEDETERMINAT, disciplina.getTip(), disciplina.getCicluStudii())
                        .orElseGet(() -> disciplinaRepository.save(Disciplina.builder()
                                .nume(NEDETERMINAT)
                                .tip(disciplina.getTip())
                                .cicluStudii(disciplina.getCicluStudii()).build()))
                        .getId(),
                Orar::setDisciplinaId);
        disciplinaRepository.deleteById(id);
        auditService.log("STERGERE", "disciplina", id, descriere(disciplina) + detaliiMutate(mutate));
    }

    private void verificaDisciplina(DisciplinaRequest r, String idCurent) {
        disciplinaRepository
                .findFirstByNumeAndTipAndCicluStudii(r.nume().trim(), r.tip(), r.cicluStudii())
                .filter(d -> !d.getId().equals(idCurent))
                .ifPresent(d -> {
                    throw conflict("Exista deja disciplina " + r.nume().trim()
                            + " (" + r.tip() + ", " + r.cicluStudii() + ")");
                });
    }

    private String descriere(Disciplina d) {
        return d.getNume() + ", tip=" + d.getTip() + ", ciclu=" + d.getCicluStudii()
                + ", departament=" + d.getDepartament();
    }

    // ---------- comune ----------

    private <T> T gaseste(MongoRepository<T, String> repo, String id, String eticheta) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, eticheta + " nu exista: " + id));
    }

    /**
     * Inainte de o stergere, trece activitatile din orar pe inregistrarea "Nedeterminat".
     * Inlocuitorul se creeaza doar daca este nevoie de el. Intoarce numarul de activitati mutate.
     */
    private int treceNedeterminat(List<Orar> activitati, String numeSters,
                                  Supplier<String> idInlocuitor, BiConsumer<Orar, String> seteaza) {
        if (activitati.isEmpty()) {
            return 0;
        }
        if (NEDETERMINAT.equals(numeSters)) {
            throw conflict("\"" + NEDETERMINAT + "\" este folosit in " + activitati.size()
                    + " activitati din orar. Completeaza-le mai intai, apoi il poti sterge.");
        }
        String idNou = idInlocuitor.get();
        activitati.forEach(o -> seteaza.accept(o, idNou));
        orarRepository.saveAll(activitati);
        return activitati.size();
    }

    private void refuzaNedeterminat(String nume) {
        if (NEDETERMINAT.equals(nume)) {
            throw conflict("\"" + NEDETERMINAT + "\" este rezervat de aplicatie si nu poate fi modificat.");
        }
    }

    private String detaliiMutate(int mutate) {
        return mutate == 0 ? "" : ", activitati trecute pe " + NEDETERMINAT + "=" + mutate;
    }

    private ResponseStatusException conflict(String mesaj) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mesaj);
    }

    private String curat(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
