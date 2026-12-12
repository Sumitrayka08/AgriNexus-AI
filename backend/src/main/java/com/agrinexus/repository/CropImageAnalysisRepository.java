package com.agrinexus.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.User;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropImageAnalysisRepository
        extends JpaRepository<CropImageAnalysis, Long> {

    List<CropImageAnalysis> findByUser(User user);
    Page<CropImageAnalysis> findByUser(User user, Pageable pageable);
}