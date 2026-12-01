package br.edu.uniesp.dearfuture.internal.capsule.controller;

import br.edu.uniesp.dearfuture.internal.capsule.dto.CapsuleMessage;
import br.edu.uniesp.dearfuture.internal.capsule.dto.CapsuleSummary;
import br.edu.uniesp.dearfuture.internal.capsule.dto.CreateCapsuleRequest;
import br.edu.uniesp.dearfuture.internal.capsule.service.CapsuleService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/capsules")
public class CapsuleController {
    private final CapsuleService service;

    public CapsuleController(CapsuleService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CapsuleSummary> create(Authentication authentication,
            @Valid @RequestBody CreateCapsuleRequest request) {
        UUID userId = UUID.fromString(authentication.getName());
        CapsuleSummary result = service.create(userId, request);
        return ResponseEntity.created(URI.create("/api/v1/capsules/" + result.id())).body(result);
    }

    @GetMapping
    public List<CapsuleSummary> list(Authentication authentication) {
        return service.list(UUID.fromString(authentication.getName()));
    }

    @GetMapping("/{id}")
    public CapsuleSummary get(Authentication authentication, @PathVariable UUID id) {
        return service.get(UUID.fromString(authentication.getName()), id);
    }

    @GetMapping("/{id}/message")
    public CapsuleMessage read(Authentication authentication, @PathVariable UUID id) {
        return service.read(UUID.fromString(authentication.getName()), id);
    }
}
