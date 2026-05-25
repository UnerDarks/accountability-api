package com.domanitech.accountability.modules.expense.itemdetails.repository;

import com.domanitech.accountability.modules.expense.itemdetails.entity.InvoiceDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;


public interface InvoiceDetailsRepository extends JpaRepository<InvoiceDetailsEntity, UUID> {
}
