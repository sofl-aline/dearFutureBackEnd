package br.edu.uniesp.dearfuture.internal.capsule.service;

import br.edu.uniesp.dearfuture.internal.auth.entity.User;
import br.edu.uniesp.dearfuture.internal.auth.repository.UserRepository;
import br.edu.uniesp.dearfuture.internal.capsule.dto.CapsuleMessage;
import br.edu.uniesp.dearfuture.internal.capsule.dto.CapsuleSummary;
import br.edu.uniesp.dearfuture.internal.capsule.dto.CreateCapsuleRequest;
import br.edu.uniesp.dearfuture.internal.capsule.entity.Capsule;
import br.edu.uniesp.dearfuture.internal.capsule.mapper.CapsuleSummaryMapper;
import br.edu.uniesp.dearfuture.internal.capsule.policy.CapsuleAvailability;
import br.edu.uniesp.dearfuture.internal.capsule.repository.CapsuleRepository;
import br.edu.uniesp.dearfuture.shared.exception.ApiException;
import br.edu.uniesp.dearfuture.shared.exception.ApiException.Code;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CapsuleService {
    private final CapsuleRepository capsules;
    private final UserRepository users;
    private final Clock clock;

    public CapsuleService(CapsuleRepository capsules, UserRepository users, Clock clock) {
        this.capsules = capsules;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public CapsuleSummary create(UUID userId, CreateCapsuleRequest input) {
        Instant now = clock.instant();
        Map<String, String> errors = new LinkedHashMap<>();
        if (input.title() == null || input.title().isBlank() || input.title().length() > 120) {
            errors.put("title", "Informe um título de até 120 caracteres.");
        }
        if (input.message() == null || input.message().isBlank() || input.message().length() > 10000) {
            errors.put("message", "Informe uma carta de até 10000 caracteres.");
        }
        if (input.opensAt() == null || !input.opensAt().isAfter(now)) {
            errors.put("opensAt", "Escolha uma data e hora futuras.");
        }
        if (!errors.isEmpty()) {
            throw new ApiException(Code.VALIDATION_ERROR, "Revise os campos informados.", errors);
        }
        User owner = users.findById(userId).orElseThrow(() ->
                new ApiException(Code.UNAUTHENTICATED, "Usuário não encontrado."));
        Capsule capsule = new Capsule(UUID.randomUUID(), owner, input.title(),
                input.message(), now, input.opensAt());
        return CapsuleSummaryMapper.toSummary(capsules.save(capsule), now);
    }

    @Transactional(readOnly = true)
    public List<CapsuleSummary> list(UUID userId) {
        Instant now = clock.instant();
        return capsules.findAllByOwner_IdOrderByCreatedAtDescIdAsc(userId).stream()
                .map(capsule -> CapsuleSummaryMapper.toSummary(capsule, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public CapsuleSummary get(UUID userId, UUID id) {
        Capsule capsule = findOwnedCapsule(userId, id);
        return CapsuleSummaryMapper.toSummary(capsule, clock.instant());
    }

    @Transactional(readOnly = true)
    public CapsuleMessage read(UUID userId, UUID id) {
        Capsule capsule = findOwnedCapsule(userId, id);
        if (!CapsuleAvailability.isAvailable(capsule.getOpensAt(), clock.instant())) {
            throw new ApiException(Code.CAPSULE_SEALED, "A cápsula ainda está selada.");
        }
        return new CapsuleMessage(capsule.getId(), capsule.getMessage());
    }

    private Capsule findOwnedCapsule(UUID userId, UUID id) {
        return capsules.findByIdAndOwner_Id(id, userId).orElseThrow(() ->
                new ApiException(Code.CAPSULE_NOT_FOUND, "Cápsula não encontrada."));
    }
}
