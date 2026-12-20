package com.agrinexus.repository;

import com.agrinexus.entity.MarketplaceBan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MarketplaceBanRepository extends JpaRepository<MarketplaceBan, Long> {
    boolean existsByUserId(Long userId);
    Optional<MarketplaceBan> findByUserId(Long userId);
}
