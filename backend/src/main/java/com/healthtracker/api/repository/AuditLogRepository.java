package com.healthtracker.api.repository;

import com.healthtracker.api.model.AuditAction;
import com.healthtracker.api.model.AuditLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Newest first. An empty email matches every line.
    @Query("""
            select a from AuditLog a
            where a.action in :actions
              and (lower(a.userEmail) like lower(concat('%', :email, '%'))
                or lower(a.actorEmail) like lower(concat('%', :email, '%')))
            order by a.id desc""")
    List<AuditLog> search(String email, Collection<AuditAction> actions, Pageable page);
}
