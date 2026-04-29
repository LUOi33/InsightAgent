package com.insightagent;

import com.insightagent.common.AppException;
import com.insightagent.domain.KnowledgeBase;
import com.insightagent.dto.KnowledgeBaseDtos;
import com.insightagent.repository.KnowledgeBaseRepository;
import com.insightagent.security.Role;
import com.insightagent.security.UserPrincipal;
import com.insightagent.service.KnowledgeBaseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KnowledgeBaseServiceTest {
    private KnowledgeBaseRepository repository;
    private KnowledgeBaseService service;
    private UUID ownerId;
    private KnowledgeBase knowledgeBase;

    @BeforeEach
    void setUp() {
        repository = mock(KnowledgeBaseRepository.class);
        service = new KnowledgeBaseService(repository);
        ownerId = UUID.randomUUID();
        knowledgeBase = new KnowledgeBase(UUID.randomUUID(), "Ops", "docs", ownerId, Instant.now(), Instant.now());
        when(repository.findById(knowledgeBase.id())).thenReturn(Optional.of(knowledgeBase));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void ownerCanReadKnowledgeBase() {
        assertThat(service.get(knowledgeBase.id(), principal(ownerId, Role.USER))).isEqualTo(knowledgeBase);
    }

    @Test
    void adminCanReadKnowledgeBase() {
        assertThat(service.get(knowledgeBase.id(), principal(UUID.randomUUID(), Role.ADMIN))).isEqualTo(knowledgeBase);
    }

    @Test
    void differentUserCannotReadKnowledgeBase() {
        assertThatThrownBy(() -> service.get(knowledgeBase.id(), principal(UUID.randomUUID(), Role.USER)))
                .isInstanceOf(AppException.class);
    }

    @Test
    void createAssignsOwner() {
        UserPrincipal principal = principal(ownerId, Role.USER);
        KnowledgeBase created = service.create(new KnowledgeBaseDtos.UpsertKnowledgeBaseRequest("Runbooks", "ops"), principal);
        assertThat(created.ownerId()).isEqualTo(ownerId);
    }

    private UserPrincipal principal(UUID id, Role role) {
        return new UserPrincipal(id, "user-" + id, role);
    }
}

