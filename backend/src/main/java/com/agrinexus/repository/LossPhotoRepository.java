package com.agrinexus.repository;

import com.agrinexus.entity.LossPhoto;
import com.agrinexus.entity.LossReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LossPhotoRepository extends JpaRepository<LossPhoto, Long> {
    List<LossPhoto> findByLossReportOrderByIdAsc(LossReport report);

    @Query("SELECT COALESCE(SUM(p.sizeBytes), 0) FROM LossPhoto p WHERE p.lossReport.user.id = :userId")
    long sumBytesByUserId(@Param("userId") Long userId);
}
