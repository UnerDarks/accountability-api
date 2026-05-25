package com.domanitech.accountability.modules.expense.itemdetails.repository;

import com.domanitech.accountability.modules.expense.itemdetails.entity.ReceiptDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ReceiptDetailsRepository extends JpaRepository<ReceiptDetailsEntity, UUID> {
}
