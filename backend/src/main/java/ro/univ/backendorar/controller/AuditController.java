package ro.univ.backendorar.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ro.univ.backendorar.model.AuditLog;
import ro.univ.backendorar.repository.AuditLogRepository;
import java.util.List;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    @GetMapping
    public List<AuditLog> get(@RequestParam(defaultValue = "50") int limit) {
        int dimensiune = Math.min(Math.max(limit, 1), 500);
        return auditLogRepository.findAllByOrderByTimestampDesc(PageRequest.of(0, dimensiune));
    }
}