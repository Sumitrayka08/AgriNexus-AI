package com.agrinexus.repository;

import com.agrinexus.entity.ScanFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ScanFeedbackRepository extends JpaRepository<ScanFeedback, Long> {

    Optional<ScanFeedback> findByAnalysisId(Long analysisId);

    List<ScanFeedback> findByAnalysisIdIn(Collection<Long> analysisIds);

    long countByIsCorrectTrue();

    long countByIsCorrectFalse();

    List<ScanFeedback> findTop20ByOrderByUpdatedAtDesc();
}
