package com.agrinexus.repository;

import com.agrinexus.entity.LossReport;
import com.agrinexus.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LossReportRepository extends JpaRepository<LossReport, Long> {
    Page<LossReport> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    Optional<LossReport> findByPublicReportId(String publicReportId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM LossReport r WHERE r.id = :id")
    Optional<LossReport> findByIdForUpdate(@Param("id") Long id);
}
