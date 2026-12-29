package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "audit_log")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {
    @Id
    private String id;
    private String actiune;
    private String entitate;
    private String entitateId;
    private String utilizator;
    private Instant timestamp;
    private String detalii;
}
