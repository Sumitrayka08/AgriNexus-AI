package com.agrinexus.repository;

import com.agrinexus.entity.HarvestPool;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HarvestPoolRepository extends JpaRepository<HarvestPool, Long> {
    List<HarvestPool> findAllByOrderByDispatchDateAscIdDesc();
}
