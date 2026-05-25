package com.domanitech.accountability.modules.identity.user.service;

import com.domanitech.accountability.modules.audit.enums.AuditAction;
import com.domanitech.accountability.modules.audit.service.AuditService;
import com.domanitech.accountability.modules.identity.role.repository.RoleRepository;
import com.domanitech.accountability.modules.identity.user.entity.UserEntity;
import com.domanitech.accountability.modules.identity.user.entity.UserRoleEntity;
import com.domanitech.accountability.modules.identity.user.repository.UserRepository;
import com.domanitech.accountability.modules.identity.user.repository.UserRoleRepository;
import com.domanitech.accountability.modules.identity.user.request.ChangePasswordRequest;
import com.domanitech.accountability.modules.identity.user.request.UpdateProfileRequest;
import com.domanitech.accountability.modules.identity.user.request.UserRequest;
import com.domanitech.accountability.modules.identity.user.response.UserNameResponse;
import com.domanitech.accountability.modules.identity.user.response.UserResponse;
import com.domanitech.accountability.shared.exception.http.BadRequestException;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository     repository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private RoleRepository     roleRepository;
    @Mock private PasswordEncoder    encoder;
    @Mock private AuditService       auditService;

    @InjectMocks
    private UserService service;

    private static final String EMAIL = "user@test.com";

    // ── createUser ────────────────────────────────────────────────────────────

    @Test
    void createUser_whenEmailIsUnique_savesAndReturnsResponse() {
        UserRequest req = new UserRequest("Alice", EMAIL, "pass123", null);
        UserEntity saved = userEntity(EMAIL);

        when(repository.existsByEmail(EMAIL)).thenReturn(false);
        when(repository.save(any())).thenReturn(saved);
        when(encoder.encode("pass123")).thenReturn("encoded");
        when(roleRepository.findByName("USER")).thenReturn(Optional.empty());
        when(userRoleRepository.findByUser_Id(any())).thenReturn(List.of());

        UserResponse response = service.createUser(req);

        assertThat(response.email()).isEqualTo(EMAIL);
        verify(repository).save(any(UserEntity.class));
        verify(auditService).log(eq(AuditAction.CREATE), eq("USER"), anyString(), anyString());
    }

    @Test
    void createUser_whenEmailTaken_throwsConflictException() {
        when(repository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(new UserRequest("Alice", EMAIL, "pass", null)))
                .isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void createUser_assignsDefaultUserRole_whenRoleExists() {
        UserRequest req = new UserRequest("Alice", EMAIL, "pass123", null);
        UserEntity saved = userEntity(EMAIL);

        when(repository.existsByEmail(EMAIL)).thenReturn(false);
        when(repository.save(any())).thenReturn(saved);
        when(encoder.encode(anyString())).thenReturn("encoded");

        var defaultRole = mock(com.domanitech.accountability.modules.identity.role.entity.RoleEntity.class);
        when(defaultRole.getId()).thenReturn(UUID.randomUUID());
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(defaultRole));
        when(userRoleRepository.save(any())).thenReturn(mock(UserRoleEntity.class));
        when(userRoleRepository.findByUser_Id(any())).thenReturn(List.of());

        service.createUser(req);

        verify(userRoleRepository).save(any(UserRoleEntity.class));
    }

    // ── findByEmail ───────────────────────────────────────────────────────────

    @Test
    void findByEmail_whenFound_returnsResponse() {
        UserEntity user = userEntity(EMAIL);
        when(repository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(userRoleRepository.findByUser_Id(any())).thenReturn(List.of());

        UserResponse response = service.findByEmail(EMAIL);
        assertThat(response.email()).isEqualTo(EMAIL);
    }

    @Test
    void findByEmail_whenNotFound_throwsNotFoundException() {
        when(repository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByEmail(EMAIL))
                .isInstanceOf(NotFoundException.class);
    }

    // ── findById ──────────────────────────────────────────────────────────────

    @Test
    void findById_whenFound_returnsResponse() {
        UUID id = UUID.randomUUID();
        UserEntity user = userEntity(EMAIL);
        user.setId(id);

        when(repository.findById(id)).thenReturn(Optional.of(user));
        when(userRoleRepository.findByUser_Id(id)).thenReturn(List.of());

        UserResponse response = service.findById(id);
        assertThat(response.email()).isEqualTo(EMAIL);
    }

    @Test
    void findById_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id))
                .isInstanceOf(NotFoundException.class);
    }

    // ── findAll ───────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsMappedUsers() {
        when(repository.findAll()).thenReturn(List.of(userEntity("a@test.com"), userEntity("b@test.com")));
        when(userRoleRepository.findByUser_Id(any())).thenReturn(List.of());

        List<UserResponse> result = service.findAll();
        assertThat(result).hasSize(2);
    }

    @Test
    void findAllNames_returnsMappedNameResponses() {
        UserEntity u1 = userEntity("a@test.com");
        u1.setUsername("Alice");
        UserEntity u2 = userEntity("b@test.com");
        u2.setUsername("Bob");

        when(repository.findAll()).thenReturn(List.of(u1, u2));

        List<UserNameResponse> names = service.findAllNames();
        assertThat(names).extracting(UserNameResponse::username)
                .containsExactlyInAnyOrder("Alice", "Bob");
    }

    // ── updateUser ────────────────────────────────────────────────────────────

    @Test
    void updateUser_whenEmailUnchanged_updatesAndReturns() {
        UUID id = UUID.randomUUID();
        UserEntity existing = userEntity(EMAIL);
        existing.setId(id);
        UserRequest req = new UserRequest("NewName", EMAIL, null, null);

        when(repository.findById(id)).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenReturn(existing);
        when(userRoleRepository.findByUser_Id(any())).thenReturn(List.of());

        UserResponse response = service.updateUser(id, req);
        assertThat(response.username()).isEqualTo("NewName");
        verify(auditService).log(eq(AuditAction.UPDATE), anyString(), anyString(), anyString());
    }

    @Test
    void updateUser_whenNewEmailTaken_throwsConflictException() {
        UUID id = UUID.randomUUID();
        UserEntity existing = userEntity("old@test.com");
        existing.setId(id);

        when(repository.findById(id)).thenReturn(Optional.of(existing));
        when(repository.existsByEmail("new@test.com")).thenReturn(true);

        assertThatThrownBy(() -> service.updateUser(id, new UserRequest("Name", "new@test.com", null, null)))
                .isInstanceOf(ConflictException.class);
    }

    // ── updateProfile ─────────────────────────────────────────────────────────

    @Test
    void updateProfile_updatesUsernameAndPhone() {
        UserEntity user = userEntity(EMAIL);
        when(repository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(repository.save(any())).thenReturn(user);
        when(userRoleRepository.findByUser_Id(any())).thenReturn(List.of());

        UpdateProfileRequest req = new UpdateProfileRequest("NewUsername", "+5511999999999");
        UserResponse response = service.updateProfile(EMAIL, req);

        assertThat(response.username()).isEqualTo("NewUsername");
        assertThat(user.getPhone()).isEqualTo("+5511999999999");
    }

    // ── changePassword ────────────────────────────────────────────────────────

    @Test
    void changePassword_withCorrectCurrentPassword_encodesAndSaves() {
        UserEntity user = userEntity(EMAIL);
        user.setPassword("encoded-current");

        when(repository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(encoder.matches("current", "encoded-current")).thenReturn(true);
        when(encoder.encode("newPass")).thenReturn("encoded-new");

        service.changePassword(EMAIL, new ChangePasswordRequest("current", "newPass"));

        assertThat(user.getPassword()).isEqualTo("encoded-new");
        verify(repository).save(user);
        verify(auditService).log(eq(AuditAction.CHANGE_PASSWORD), anyString(), anyString(), anyString());
    }

    @Test
    void changePassword_withWrongCurrentPassword_throwsBadRequestException() {
        UserEntity user = userEntity(EMAIL);
        user.setPassword("encoded-current");

        when(repository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(encoder.matches("wrong", "encoded-current")).thenReturn(false);

        assertThatThrownBy(() -> service.changePassword(EMAIL, new ChangePasswordRequest("wrong", "new")))
                .isInstanceOf(BadRequestException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void changePassword_whenUserNotFound_throwsNotFoundException() {
        when(repository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changePassword(EMAIL, new ChangePasswordRequest("cur", "new")))
                .isInstanceOf(NotFoundException.class);
    }

    // ── deleteUser ────────────────────────────────────────────────────────────

    @Test
    void deleteUser_whenFound_deletesAndLogs() {
        UUID id = UUID.randomUUID();
        UserEntity user = userEntity(EMAIL);
        user.setId(id);

        when(repository.findById(id)).thenReturn(Optional.of(user));

        service.deleteUser(id);

        verify(repository).delete(user);
        verify(auditService).log(eq(AuditAction.DELETE), anyString(), anyString(), anyString());
    }

    @Test
    void deleteUser_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteUser(id))
                .isInstanceOf(NotFoundException.class);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private UserEntity userEntity(String email) {
        UserEntity e = UserEntity.builder()
                .username("testuser")
                .email(email)
                .password("encoded")
                .build();
        e.setId(UUID.randomUUID());
        return e;
    }
}
