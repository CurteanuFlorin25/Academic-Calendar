package ro.univ.backendorar.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ro.univ.backendorar.model.CadruDidactic;
import java.util.Optional;

public interface CadruDidacticRepository extends MongoRepository<CadruDidactic, String> {
    Optional<CadruDidactic> findFirstByNume(String nume);
}
