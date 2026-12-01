package com.iams.repo;

import com.iams.domain.FindingCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FindingCategoryRepository extends JpaRepository<FindingCategory, Long> {

}
