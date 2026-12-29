package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "discipline")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Disciplina {
    @Id
    private String id;
    private String nume;
    private TipActivitate tip;
    private String departament;
    private CicluStudii cicluStudii;
}
