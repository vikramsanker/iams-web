package com.iams.repo;

import com.iams.domain.SopDocument;
import com.iams.domain.SopStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SopDocumentRepository extends JpaRepository<SopDocument, Long> {
    List<SopDocument> findByStatusOrderByDocNo(SopStatus status);
    List<SopDocument> findAllByOrderByDocNo();
    boolean existsByDocNo(String docNo);
}
