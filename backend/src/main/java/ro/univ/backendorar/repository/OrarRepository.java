package ro.univ.backendorar.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ro.univ.backendorar.model.Orar;
import ro.univ.backendorar.model.Zi;

import java.util.List;

public interface OrarRepository extends MongoRepository<Orar, String> {

    List<Orar> findByZiAndAnUniversitar(Zi zi, String anUniversitar);
    List<Orar> findBySalaId(String salaId);
    List<Orar> findByGrupaId(String grupaId);
    List<Orar> findByCadruId(String cadruId);
    List<Orar> findByDisciplinaId(String disciplinaId);
}
