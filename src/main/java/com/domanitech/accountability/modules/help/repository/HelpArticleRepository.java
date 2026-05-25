package com.domanitech.accountability.modules.help.repository;

import com.domanitech.accountability.modules.help.entity.HelpArticleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HelpArticleRepository extends JpaRepository<HelpArticleEntity, UUID> {

    List<HelpArticleEntity> findAllByOrderByDisplayOrderAscCreatedAtAsc();

    List<HelpArticleEntity> findByPublishedTrueOrderByDisplayOrderAscCreatedAtAsc();
}
