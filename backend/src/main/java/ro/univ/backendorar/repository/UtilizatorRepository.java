package ro.univ.backendorar.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import ro.univ.backendorar.model.Rol;
import ro.univ.backendorar.model.Utilizator;

import java.util.Optional;

public interface UtilizatorRepository extends MongoRepository<Utilizator, String> {

    Optional<Utilizator> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRol(Rol rol);
}
