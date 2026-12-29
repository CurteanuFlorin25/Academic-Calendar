package ro.univ.backendorar.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Service;
import ro.univ.backendorar.model.AuditLog;
import ro.univ.backendorar.repository.AuditLogRepository;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public void log(String actiune, String entitate, String entitateId, String detalii) {
        String utilizator = utilizatorCurent();

        auditLogRepository.save(AuditLog.builder()
                .actiune(actiune)
                .entitate(entitate)
                .entitateId(entitateId)
                .utilizator(utilizator)
                .timestamp(Instant.now())
                .detalii(detalii)
                .build());

        log.info("AUDIT actiune={} entitate={} id={} utilizator={} detalii={}",
                actiune, entitate, entitateId, utilizator, detalii);
    }

    private String utilizatorCurent() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "sistem";
        }
        return auth.getName();
    }
}
