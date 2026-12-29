package ro.univ.backendorar.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ro.univ.backendorar.model.CicluStudii;
import ro.univ.backendorar.model.Grupa;
import java.util.Optional;

public interface GrupaRepository extends MongoRepository<Grupa, String> {
    Optional<Grupa> findFirstByCodGrupaAndAnStudiuAndCicluStudii(
            String codGrupa, int anStudiu, CicluStudii cicluStudii);
}
