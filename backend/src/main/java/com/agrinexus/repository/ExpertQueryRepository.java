package com.agrinexus.repository;

import com.agrinexus.entity.ExpertQuery;
import com.agrinexus.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExpertQueryRepository extends JpaRepository<ExpertQuery, Long> {
    List<ExpertQuery> findByFarmerOrderByCreatedAtDesc(User farmer);
    Page<ExpertQuery> findByFarmer(User farmer, Pageable pageable);
    List<ExpertQuery> findByExpertOrderByCreatedAtDesc(User expert);
    List<ExpertQuery> findByStatusOrderByCreatedAtDesc(String status);
    Page<ExpertQuery> findByStatus(String status, Pageable pageable);
    List<ExpertQuery> findAllByOrderByCreatedAtDesc();
}