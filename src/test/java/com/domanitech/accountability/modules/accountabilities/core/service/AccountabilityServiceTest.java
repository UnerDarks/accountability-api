package com.domanitech.accountability.modules.accountabilities.core.service;

import com.domanitech.accountability.infrastructure.storage.service.StorageService;
import com.domanitech.accountability.modules.accountabilities.core.entity.AccountabilityEntity;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityStatus;
import com.domanitech.accountability.modules.accountabilities.core.enums.AccountabilityType;
import com.domanitech.accountability.modules.accountabilities.core.repository.AccountabilityRepository;
import com.domanitech.accountability.modules.accountabilities.core.request.CreateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.request.UpdateAccountabilityRequest;
import com.domanitech.accountability.modules.accountabilities.core.response.AccountabilityResponse;
import com.domanitech.accountability.modules.accountabilities.historic.service.AccountabilityHistoricService;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.project.repository.ProjectRepository;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountabilityServiceTest {

    @Mock private AccountabilityRepository       repository;
    @Mock private UserRepository                 userRepository;
    @Mock private ProjectRepository              projectRepository;
    @Mock private StorageService                 storageService;
    @Mock private ApplicationEventPublisher      eventPublisher;
    @Mock private AccountabilityHistoricService  historicService;

    @InjectMocks
    private AccountabilityService service;

    private static final String EMAIL = "user@test.com";

    // ── create ────────────────────────────────────────────────────────────────

    @Test
    void create_whenTitleIsUnique_savesAndReturnsResponse() {
        CreateAccountabilityRequest req = createRequest("My Report", null);
        UserEntity user = user(EMAIL);
        AccountabilityEntity saved = savedEntity("My Report", user);

        when(repository.existsByTitle("My Report")).thenReturn(false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(repository.existsByCode(anyString())).thenReturn(false);
        when(repository.save(any())).thenReturn(saved);

        AccountabilityResponse response = service.create(req, EMAIL);

        assertThat(response.title()).isEqualTo("My Report");
        verify(repository).save(any(AccountabilityEntity.class));
        verify(historicService).record(any(), isNull(), eq(AccountabilityStatus.DRAFT),
                any(), anyString(), anyString(), isNull());
    }

    @Test
    void create_whenTitleAlreadyExists_throwsConflictException() {
        when(repository.existsByTitle("Duplicate")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createRequest("Duplicate", null), EMAIL))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Duplicate");

        verify(repository, never()).save(any());
    }

    @Test
    void create_whenUserNotFound_throwsNotFoundException() {
        when(repository.existsByTitle(anyString())).thenReturn(false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(createRequest("Title", null), EMAIL))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void create_withProjectId_looksUpProject() {
        UUID projectId = UUID.randomUUID();
        CreateAccountabilityRequest req = createRequestWithProject("Report", projectId);
        UserEntity user = user(EMAIL);

        when(repository.existsByTitle("Report")).thenReturn(false);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(repository.existsByCode(anyString())).thenReturn(false);
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(req, EMAIL))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(projectId.toString());
    }

    // ── findById ──────────────────────────────────────────────────────────────

    @Test
    void findById_whenFound_returnsResponse() {
        UUID id = UUID.randomUUID();
        AccountabilityEntity entity = savedEntity("Report", user(EMAIL));
        entity.setId(id);

        when(repository.findById(id)).thenReturn(Optional.of(entity));

        AccountabilityResponse response = service.findById(id);
        assertThat(response.title()).isEqualTo("Report");
    }

    @Test
    void findById_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    // ── findAll ───────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsMappedList() {
        UserEntity u = user(EMAIL);
        when(repository.findAll()).thenReturn(List.of(
                savedEntity("R1", u),
                savedEntity("R2", u)
        ));

        List<AccountabilityResponse> result = service.findAll();
        assertThat(result).hasSize(2);
        assertThat(result).extracting(AccountabilityResponse::title)
                .containsExactly("R1", "R2");
    }

    // ── update ────────────────────────────────────────────────────────────────

    @Test
    void update_whenFoundAndTitleUnchanged_savesAndReturns() {
        UUID id = UUID.randomUUID();
        AccountabilityEntity entity = savedEntity("Title", user(EMAIL));
        entity.setId(id);
        UpdateAccountabilityRequest req = updateRequest("Title");

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(any())).thenReturn(entity);

        AccountabilityResponse response = service.update(id, req);
        assertThat(response.title()).isEqualTo("Title");
    }

    @Test
    void update_whenTitleChangedAndTaken_throwsConflictException() {
        UUID id = UUID.randomUUID();
        AccountabilityEntity entity = savedEntity("OldTitle", user(EMAIL));

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.existsByTitle("NewTitle")).thenReturn(true);

        assertThatThrownBy(() -> service.update(id, updateRequest("NewTitle")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void update_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(id, updateRequest("Any")))
                .isInstanceOf(NotFoundException.class);
    }

    // ── delete ────────────────────────────────────────────────────────────────

    @Test
    void delete_whenFound_softDeletesAndRecordsHistoric() {
        UUID id = UUID.randomUUID();
        AccountabilityEntity entity = savedEntity("Report", user(EMAIL));
        entity.setId(id);
        entity.setStatus(AccountabilityStatus.DRAFT);

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(any())).thenReturn(entity);

        service.delete(id);

        assertThat(entity.getStatus()).isEqualTo(AccountabilityStatus.CANCELLED);
        assertThat(entity.getDeletedAt()).isNotNull();
        verify(repository).save(entity);
        verify(historicService).record(any(), eq(AccountabilityStatus.DRAFT),
                eq(AccountabilityStatus.CANCELLED), isNull(), anyString(), anyString(), isNull());
    }

    @Test
    void delete_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(NotFoundException.class);
    }

    // ── sendToReview ──────────────────────────────────────────────────────────

    @Test
    void sendToReview_changesStatusToSubmitted() {
        UUID id = UUID.randomUUID();
        AccountabilityEntity entity = savedEntity("Report", user(EMAIL));
        entity.setStatus(AccountabilityStatus.DRAFT);
        UserEntity u = user(EMAIL);
        u.setId(UUID.randomUUID());

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(u));

        service.sendToReview(id, EMAIL);

        assertThat(entity.getStatus()).isEqualTo(AccountabilityStatus.SUBMITTED);
        verify(repository).save(entity);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private UserEntity user(String email) {
        UserEntity u = UserEntity.builder()
                .username("testuser")
                .email(email)
                .password("encoded")
                .build();
        u.setId(UUID.randomUUID());
        return u;
    }

    private AccountabilityEntity savedEntity(String title, UserEntity user) {
        AccountabilityEntity e = AccountabilityEntity.builder()
                .code("ACC-2026-1234")
                .title(title)
                .status(AccountabilityStatus.DRAFT)
                .type(AccountabilityType.MONTHLY)
                .totalAmount(BigDecimal.ZERO)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(30))
                .user(user)
                .build();
        e.setId(UUID.randomUUID());
        return e;
    }

    private CreateAccountabilityRequest createRequest(String title, UUID projectId) {
        return new CreateAccountabilityRequest(
                title, "desc", AccountabilityType.MONTHLY, null,
                LocalDate.now(), LocalDate.now().plusDays(30), projectId, null
        );
    }

    private CreateAccountabilityRequest createRequestWithProject(String title, UUID projectId) {
        return createRequest(title, projectId);
    }

    private UpdateAccountabilityRequest updateRequest(String title) {
        return new UpdateAccountabilityRequest(
                title, "updated desc", null, AccountabilityType.MONTHLY, null, null, null
        );
    }
}
