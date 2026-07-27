package br.com.loghub.api.repository;

import br.com.loghub.api.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long>,
        JpaSpecificationExecutor<AuditLog> {

    List<AuditLog> findByEventID(String eventID);

    List<AuditLog> findByTypeEvent(String typeEvent);

    Page<AuditLog> findByUserId(
            String userId,
            Pageable pageable);

    List<AuditLog> findByStatus(String status);

    @Query("""
            SELECT a
            FROM AuditLog a
            WHERE a.timestamp >= :dataInicio
            AND a.timestamp <= :dataFim
            """)
    List<AuditLog> findByTimestampRange(
            OffsetDateTime dataInicio,
            OffsetDateTime dataFim);

    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.status = :status")
    Long countByStatus(String status);

    @Query(value = "SELECT COUNT(DISTINCT user_id) FROM audit_logs", nativeQuery = true)
    Long countByUser();

    @Query(value = """
            SELECT COUNT(*)
            FROM audit_logs
            WHERE status = 'SUCCESS'
            """, nativeQuery = true)
    Long countSuccess();

    @Query(value = """
            SELECT COUNT(*)
            FROM audit_logs
            WHERE status = 'FAILURE'
            """, nativeQuery = true)
    Long countFailure();
}