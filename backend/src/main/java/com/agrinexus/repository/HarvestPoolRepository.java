package com.agrinexus.repository;

import com.agrinexus.entity.HarvestPool;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HarvestPoolRepository extends JpaRepository<HarvestPool, Long> {
    List<HarvestPool> findAllByOrderByDispatchDateAscIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM HarvestPool p WHERE p.id = :id")
    Optional<HarvestPool> findByIdForUpdate(@Param("id") Long id);
}
