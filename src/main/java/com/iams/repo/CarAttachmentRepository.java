package com.iams.repo;

import com.iams.domain.CarAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CarAttachmentRepository extends JpaRepository<CarAttachment, Long> {
}
