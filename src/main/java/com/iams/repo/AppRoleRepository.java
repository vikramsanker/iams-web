package com.iams.repo;

import com.iams.domain.AppRole;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppRoleRepository extends JpaRepository<AppRole, Long> {
    Optional<AppRole> findByName(String name);

    /** The stored name, ignoring unsaved changes to the entity. */
    @Query("select r.name from AppRole r where r.id = :id")
    String findNameById(@Param("id") Long id);
}
