package com.clientledger.repository;

import com.clientledger.domain.Client;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {

    Optional<Client> findByIdAndOwnerId(UUID id, UUID ownerId);

    Page<Client> findAllByOwnerId(UUID ownerId, Pageable pageable);

    @Query("""
            SELECT c FROM Client c
            WHERE c.owner.id = :ownerId
              AND (
                LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(COALESCE(c.company, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
              )
            """)
    Page<Client> searchByOwnerId(@Param("ownerId") UUID ownerId, @Param("search") String search, Pageable pageable);

    long countByOwnerId(UUID ownerId);
}
