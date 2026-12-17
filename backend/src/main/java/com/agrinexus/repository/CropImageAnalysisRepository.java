package com.agrinexus.repository;

import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface CropImageAnalysisRepository extends JpaRepository<CropImageAnalysis, Long> {

    List<CropImageAnalysis> findByUser(User user);

    Page<CropImageAnalysis> findByUser(User user, Pageable pageable);

    @Query("""
            SELECT c FROM CropImageAnalysis c
            WHERE c.user = :user
              AND LOWER(COALESCE(c.disease, '')) LIKE :diseasePattern
              AND (:cropPattern = '%'
                   OR LOWER(COALESCE(c.selectedCrop, '')) LIKE :cropPattern
                   OR LOWER(COALESCE(c.disease, '')) LIKE :cropPattern)
              AND c.createdAt >= :fromDate
              AND c.createdAt <= :toDate
            """)
    Page<CropImageAnalysis> findFilteredByUser(
            @Param("user") User user,
            @Param("diseasePattern") String diseasePattern,
            @Param("cropPattern") String cropPattern,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );

    @Query("""
            SELECT c FROM CropImageAnalysis c
            WHERE c.user = :user
              AND LOWER(COALESCE(c.disease, '')) LIKE :diseasePattern
              AND (:cropPattern = '%'
                   OR LOWER(COALESCE(c.selectedCrop, '')) LIKE :cropPattern
                   OR LOWER(COALESCE(c.disease, '')) LIKE :cropPattern)
              AND c.createdAt >= :fromDate
              AND c.createdAt <= :toDate
            ORDER BY c.createdAt ASC
            """)
    List<CropImageAnalysis> findFilteredByUserOrdered(
            @Param("user") User user,
            @Param("diseasePattern") String diseasePattern,
            @Param("cropPattern") String cropPattern,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate
    );
}
