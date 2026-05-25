package com.domanitech.accountability.modules.support.repository;

import com.domanitech.accountability.modules.support.entity.SupportTicketEntity;
import com.domanitech.accountability.modules.support.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface SupportTicketRepository extends JpaRepository<SupportTicketEntity, UUID> {

    List<SupportTicketEntity> findByUserEmailOrderByCreatedAtDesc(String email);

    List<SupportTicketEntity> findAllByOrderByCreatedAtDesc();

    List<SupportTicketEntity> findByStatusOrderByCreatedAtDesc(TicketStatus status);

    boolean existsByProtocol(String protocol);

    long countByUserEmailAndStatus(String email, TicketStatus status);

    long countByStatus(TicketStatus status);
}
