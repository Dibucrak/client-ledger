package com.clientledger.repository;

import com.clientledger.domain.Project;
import com.clientledger.domain.ProjectStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @EntityGraph(attributePaths = {"client"})
    Optional<Project> findByIdAndOwnerId(UUID id, UUID ownerId);

    @EntityGraph(attributePaths = {"client"})
    @Query("""
            SELECT p FROM Project p
            WHERE p.owner.id = :ownerId
              AND (:status IS NULL OR p.status = :status)
              AND (:clientId IS NULL OR p.client.id = :clientId)
            """)
    Page<Project> findFiltered(@Param("ownerId") UUID ownerId,
                               @Param("status") ProjectStatus status,
                               @Param("clientId") UUID clientId,
                               Pageable pageable);

    long countByOwnerIdAndStatus(UUID ownerId, ProjectStatus status);

    boolean existsByClientIdAndOwnerId(UUID clientId, UUID ownerId);
}
