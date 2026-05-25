package com.domanitech.accountability.modules.category.mapper;

import com.domanitech.accountability.modules.category.entity.CategoryEntity;
import com.domanitech.accountability.modules.category.request.CreateCategoryRequest;
import com.domanitech.accountability.modules.category.request.UpdateCategoryRequest;
import com.domanitech.accountability.modules.category.response.CategoryResponse;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryMapperTest {

    @Test
    void toEntity_mapsNameAndDescription() {
        CreateCategoryRequest req = new CreateCategoryRequest("Food", "Food expenses");
        CategoryEntity entity = CategoryMapper.toEntity(req);

        assertThat(entity.getName()).isEqualTo("Food");
        assertThat(entity.getDescription()).isEqualTo("Food expenses");
        assertThat(entity.isActive()).isTrue();
    }

    @Test
    void toEntity_withNullDescription_setsNull() {
        CreateCategoryRequest req = new CreateCategoryRequest("Travel", null);
        CategoryEntity entity = CategoryMapper.toEntity(req);

        assertThat(entity.getName()).isEqualTo("Travel");
        assertThat(entity.getDescription()).isNull();
    }

    @Test
    void toEntity_alwaysSetsActiveTrue() {
        CreateCategoryRequest req = new CreateCategoryRequest("Misc", null);
        assertThat(CategoryMapper.toEntity(req).isActive()).isTrue();
    }

    @Test
    void toResponse_mapsAllFields() {
        UUID id  = UUID.randomUUID();
        Instant now = Instant.now();

        CategoryEntity entity = CategoryEntity.builder()
                .name("Transport")
                .description("Transport costs")
                .build();
        entity.setId(id);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);

        CategoryResponse response = CategoryMapper.toResponse(entity);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.name()).isEqualTo("Transport");
        assertThat(response.description()).isEqualTo("Transport costs");
        assertThat(response.isActive()).isTrue();
        assertThat(response.createdAt()).isEqualTo(now);
        assertThat(response.updatedAt()).isEqualTo(now);
    }

    @Test
    void toResponse_inactiveEntity_reflectsInactiveFlag() {
        CategoryEntity entity = new CategoryEntity();
        entity.setName("Deprecated");
        entity.setActive(false);

        CategoryResponse response = CategoryMapper.toResponse(entity);
        assertThat(response.isActive()).isFalse();
    }

    @Test
    void updateEntity_updatesNameAndDescription() {
        CategoryEntity entity = new CategoryEntity();
        entity.setName("Old Name");
        entity.setDescription("Old Desc");

        UpdateCategoryRequest req = new UpdateCategoryRequest("New Name", "New Desc");
        CategoryMapper.updateEntity(req, entity);

        assertThat(entity.getName()).isEqualTo("New Name");
        assertThat(entity.getDescription()).isEqualTo("New Desc");
    }

    @Test
    void updateEntity_withNullDescription_setsNull() {
        CategoryEntity entity = new CategoryEntity();
        entity.setName("Name");
        entity.setDescription("Some desc");

        CategoryMapper.updateEntity(new UpdateCategoryRequest("Name", null), entity);

        assertThat(entity.getDescription()).isNull();
    }
}
