package com.clientledger.repository;

import com.clientledger.domain.Invoice;
import com.clientledger.domain.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    @EntityGraph(attributePaths = {"project", "project.client", "items"})
    Optional<Invoice> findByIdAndOwnerId(UUID id, UUID ownerId);

    @EntityGraph(attributePaths = {"project", "project.client", "items"})
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.owner.id = :ownerId
              AND (:status IS NULL OR i.status = :status)
              AND (:projectId IS NULL OR i.project.id = :projectId)
              AND (:overdueOnly = false OR (i.status = com.clientledger.domain.InvoiceStatus.SENT AND i.dueDate < :today))
            """)
    Page<Invoice> findFiltered(@Param("ownerId") UUID ownerId,
                               @Param("status") InvoiceStatus status,
                               @Param("projectId") UUID projectId,
                               @Param("overdueOnly") boolean overdueOnly,
                               @Param("today") LocalDate today,
                               Pageable pageable);

    @EntityGraph(attributePaths = {"project", "project.client", "items"})
    List<Invoice> findTop5ByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    @Query("SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i WHERE i.owner.id = :ownerId AND i.status = :status")
    BigDecimal sumTotalAmountByOwnerIdAndStatus(@Param("ownerId") UUID ownerId, @Param("status") InvoiceStatus status);

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i
            WHERE i.owner.id = :ownerId
              AND i.status = com.clientledger.domain.InvoiceStatus.SENT
              AND i.dueDate < :today
            """)
    BigDecimal sumOverdueAmount(@Param("ownerId") UUID ownerId, @Param("today") LocalDate today);

    @Query("""
            SELECT COUNT(i) FROM Invoice i
            WHERE i.owner.id = :ownerId
              AND i.status = com.clientledger.domain.InvoiceStatus.SENT
              AND i.dueDate < :today
            """)
    long countOverdue(@Param("ownerId") UUID ownerId, @Param("today") LocalDate today);

    long countByOwnerId(UUID ownerId);

    boolean existsByProjectIdAndOwnerId(UUID projectId, UUID ownerId);
}
