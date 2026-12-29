package ro.univ.backendorar.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ro.univ.backendorar.model.CicluStudii;
import ro.univ.backendorar.model.Disciplina;
import ro.univ.backendorar.model.TipActivitate;
import java.util.Optional;

public interface DisciplinaRepository extends MongoRepository<Disciplina, String> {
    Optional<Disciplina> findFirstByNumeAndTipAndCicluStudii(
            String nume, TipActivitate tip, CicluStudii cicluStudii);
}
