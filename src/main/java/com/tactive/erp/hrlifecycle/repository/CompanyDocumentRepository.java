package com.tactive.erp.hrlifecycle.repository;

import com.tactive.erp.hrlifecycle.entity.CompanyDocument;
import com.tactive.erp.hrlifecycle.entity.DocumentCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompanyDocumentRepository extends JpaRepository<CompanyDocument, Long> {
    boolean existsByDocCode(String docCode);
    List<CompanyDocument> findByCategory(DocumentCategory category);
}
