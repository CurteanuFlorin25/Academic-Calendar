package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "sali")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Sala {
    @Id
    private String id;
    private String numeSala;
    private int capacitate;
    private String cladire;
}
