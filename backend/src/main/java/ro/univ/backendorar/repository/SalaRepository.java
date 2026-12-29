package ro.univ.backendorar.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ro.univ.backendorar.model.Sala;
import java.util.Optional;

public interface SalaRepository extends MongoRepository<Sala, String> {
    Optional<Sala> findFirstByNumeSala(String numeSala);
}
