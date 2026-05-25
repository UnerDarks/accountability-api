package com.domanitech.accountability.modules.category.service;

import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.repository.CategoryRepository;
import com.domanitech.accountability.modules.category.request.CreateCategoryRequest;
import com.domanitech.accountability.modules.category.request.UpdateCategoryRequest;
import com.domanitech.accountability.modules.category.response.CategoryResponse;
import com.domanitech.accountability.shared.exception.http.ConflictException;
import com.domanitech.accountability.shared.exception.http.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository repository;

    @InjectMocks
    private CategoryService service;

    // ── create ────────────────────────────────────────────────────────────────

    @Test
    void create_whenNameIsUnique_savesAndReturnsResponse() {
        CreateCategoryRequest req = new CreateCategoryRequest("Food", "Food expenses");
        CategoryEntity saved = categoryEntity("Food", "Food expenses");

        when(repository.existsByName("Food")).thenReturn(false);
        when(repository.save(any())).thenReturn(saved);

        CategoryResponse response = service.create(req);

        assertThat(response.name()).isEqualTo("Food");
        verify(repository).save(any(CategoryEntity.class));
    }

    @Test
    void create_whenNameAlreadyExists_throwsConflictException() {
        when(repository.existsByName("Food")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateCategoryRequest("Food", null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Food");

        verify(repository, never()).save(any());
    }

    // ── findAll ───────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsMappedResponsesForAllEntities() {
        when(repository.findAll()).thenReturn(List.of(
                categoryEntity("Food", null),
                categoryEntity("Travel", "Business travel")
        ));

        List<CategoryResponse> result = service.findAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(CategoryResponse::name)
                .containsExactly("Food", "Travel");
    }

    @Test
    void findAll_whenEmpty_returnsEmptyList() {
        when(repository.findAll()).thenReturn(List.of());
        assertThat(service.findAll()).isEmpty();
    }

    // ── findById ──────────────────────────────────────────────────────────────

    @Test
    void findById_whenFound_returnsResponse() {
        UUID id = UUID.randomUUID();
        CategoryEntity entity = categoryEntity("Transport", null);
        entity.setId(id);

        when(repository.findById(id)).thenReturn(Optional.of(entity));

        CategoryResponse response = service.findById(id);
        assertThat(response.id()).isEqualTo(id);
        assertThat(response.name()).isEqualTo("Transport");
    }

    @Test
    void findById_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    // ── update ────────────────────────────────────────────────────────────────

    @Test
    void update_whenFoundAndNameUnchanged_savesAndReturnsResponse() {
        UUID id = UUID.randomUUID();
        CategoryEntity entity = categoryEntity("Food", "desc");
        entity.setId(id);
        UpdateCategoryRequest req = new UpdateCategoryRequest("Food", "updated desc");

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(any())).thenReturn(entity);

        CategoryResponse response = service.update(id, req);
        assertThat(response.name()).isEqualTo("Food");
        verify(repository).save(entity);
    }

    @Test
    void update_whenNameChangedAndAvailable_savesNewName() {
        UUID id = UUID.randomUUID();
        CategoryEntity entity = categoryEntity("OldName", null);
        entity.setId(id);
        UpdateCategoryRequest req = new UpdateCategoryRequest("NewName", null);

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.existsByName("NewName")).thenReturn(false);
        when(repository.save(any())).thenReturn(entity);

        service.update(id, req);
        verify(repository).save(entity);
    }

    @Test
    void update_whenNameChangedAndTaken_throwsConflictException() {
        UUID id = UUID.randomUUID();
        CategoryEntity entity = categoryEntity("OldName", null);

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.existsByName("NewName")).thenReturn(true);

        assertThatThrownBy(() -> service.update(id, new UpdateCategoryRequest("NewName", null)))
                .isInstanceOf(ConflictException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void update_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(id, new UpdateCategoryRequest("Name", null)))
                .isInstanceOf(NotFoundException.class);
    }

    // ── delete ────────────────────────────────────────────────────────────────

    @Test
    void delete_whenFound_softDeletesEntity() {
        UUID id = UUID.randomUUID();
        CategoryEntity entity = categoryEntity("Food", null);
        entity.setId(id);

        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(any())).thenReturn(entity);

        service.delete(id);

        assertThat(entity.isActive()).isFalse();
        assertThat(entity.getDeletedAt()).isNotNull();
        verify(repository).save(entity);
    }

    @Test
    void delete_whenNotFound_throwsNotFoundException() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(NotFoundException.class);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private CategoryEntity categoryEntity(String name, String description) {
        CategoryEntity e = CategoryEntity.builder()
                .name(name)
                .description(description)
                .build();
        e.setId(UUID.randomUUID());
        e.setCreatedAt(Instant.now());
        e.setUpdatedAt(Instant.now());
        return e;
    }
}
