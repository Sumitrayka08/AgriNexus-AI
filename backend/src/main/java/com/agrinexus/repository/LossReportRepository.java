package com.agrinexus.repository;

import com.agrinexus.entity.LossReport;
import com.agrinexus.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LossReportRepository extends JpaRepository<LossReport, Long> {
    Page<LossReport> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
    Optional<LossReport> findByPublicReportId(String publicReportId);
}
