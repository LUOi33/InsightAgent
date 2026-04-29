package com.insightagent.service;

import com.insightagent.common.AppException;
import com.insightagent.domain.KnowledgeBase;
import com.insightagent.dto.KnowledgeBaseDtos;
import com.insightagent.repository.KnowledgeBaseRepository;
import com.insightagent.security.Role;
import com.insightagent.security.UserPrincipal;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeBaseService {
    private final KnowledgeBaseRepository repository;

    public KnowledgeBaseService(KnowledgeBaseRepository repository) {
        this.repository = repository;
    }

    public KnowledgeBase create(KnowledgeBaseDtos.UpsertKnowledgeBaseRequest request, UserPrincipal principal) {
        Instant now = Instant.now();
        KnowledgeBase knowledgeBase = new KnowledgeBase(
                UUID.randomUUID(),
                request.name().trim(),
                request.description(),
                principal.id(),
                now,
                now
        );
        return repository.save(knowledgeBase);
    }

    public List<KnowledgeBase> list(UserPrincipal principal) {
        return repository.listForUser(principal.id(), principal.role() == Role.ADMIN);
    }

    public KnowledgeBase get(UUID id, UserPrincipal principal) {
        KnowledgeBase knowledgeBase = repository.findById(id)
                .orElseThrow(() -> AppException.notFound("Knowledge base not found"));
        requireAccess(knowledgeBase, principal);
        return knowledgeBase;
    }

    public KnowledgeBase update(UUID id, KnowledgeBaseDtos.UpsertKnowledgeBaseRequest request, UserPrincipal principal) {
        KnowledgeBase existing = get(id, principal);
        KnowledgeBase updated = new KnowledgeBase(existing.id(), request.name().trim(), request.description(),
                existing.ownerId(), existing.createdAt(), existing.updatedAt());
        return repository.update(updated);
    }

    public void delete(UUID id, UserPrincipal principal) {
        KnowledgeBase existing = get(id, principal);
        requireOwnerOrAdmin(existing, principal);
        repository.delete(id);
    }

    public void requireAccess(UUID knowledgeBaseId, UserPrincipal principal) {
        get(knowledgeBaseId, principal);
    }

    private void requireAccess(KnowledgeBase knowledgeBase, UserPrincipal principal) {
        if (principal.role() == Role.ADMIN || knowledgeBase.ownerId().equals(principal.id())) {
            return;
        }
        throw AppException.forbidden("No access to this knowledge base");
    }

    private void requireOwnerOrAdmin(KnowledgeBase knowledgeBase, UserPrincipal principal) {
        requireAccess(knowledgeBase, principal);
    }
}

