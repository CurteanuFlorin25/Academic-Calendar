package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "grupe")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Grupa {
    @Id
    private String id;
    private String codGrupa;
    private int anStudiu;
    private CicluStudii cicluStudii;
}
