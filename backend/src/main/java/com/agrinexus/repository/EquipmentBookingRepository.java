package com.agrinexus.repository;

import com.agrinexus.entity.EquipmentBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EquipmentBookingRepository extends JpaRepository<EquipmentBooking, Long> {

    @Query("""
            SELECT b FROM EquipmentBooking b
            WHERE b.equipment.id = :equipmentId
              AND b.status = 'ACCEPTED'
              AND b.id <> :excludeBookingId
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    List<EquipmentBooking> findOverlappingAccepted(
            @Param("equipmentId") Long equipmentId,
            @Param("excludeBookingId") Long excludeBookingId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    List<EquipmentBooking> findByRenterIdOrOwnerIdOrderByCreatedAtDesc(Long renterId, Long ownerId);
}
