package com.agrinexus.repository;

import com.agrinexus.entity.EquipmentListing;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EquipmentListingRepository extends JpaRepository<EquipmentListing, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EquipmentListing e WHERE e.id = :id")
    Optional<EquipmentListing> findByIdForUpdate(@Param("id") Long id);

    List<EquipmentListing> findByModerationStatusOrderByCreatedAtDesc(String moderationStatus);

    List<EquipmentListing> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
}
