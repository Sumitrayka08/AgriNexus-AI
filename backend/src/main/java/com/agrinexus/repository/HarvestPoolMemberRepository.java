package com.agrinexus.repository;

import com.agrinexus.entity.HarvestPoolMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HarvestPoolMemberRepository extends JpaRepository<HarvestPoolMember, Long> {
    List<HarvestPoolMember> findByPoolIdOrderByCreatedAtAsc(Long poolId);
    List<HarvestPoolMember> findByPoolIdInOrderByCreatedAtAsc(List<Long> poolIds);
    Optional<HarvestPoolMember> findByPoolIdAndUserId(Long poolId, Long userId);
}
