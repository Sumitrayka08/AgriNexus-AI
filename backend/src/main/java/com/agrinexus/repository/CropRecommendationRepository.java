package com.agrinexus.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agrinexus.entity.CropRecommendation;
import com.agrinexus.entity.User;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropRecommendationRepository
        extends JpaRepository<CropRecommendation, Long> {

    List<CropRecommendation> findByUser(User user);
    Page<CropRecommendation> findByUser(User user, Pageable pageable);
}