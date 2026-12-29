package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "cadre_didactice")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CadruDidactic {
    @Id
    private String id;
    private String nume;
    private String email;
    private String functie;
    private String departament;
}
