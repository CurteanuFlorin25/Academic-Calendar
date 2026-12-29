package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "utilizatori")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Utilizator {
    @Id
    private String id;
    private String username;
    private String parolaHash;
    private Rol rol;
}
