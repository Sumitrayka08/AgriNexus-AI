package com.agrinexus.service;

import com.agrinexus.dto.PhaseIDtos.*;
import com.agrinexus.entity.HarvestPool;
import com.agrinexus.entity.HarvestPoolMember;
import com.agrinexus.entity.User;
import com.agrinexus.repository.HarvestPoolMemberRepository;
import com.agrinexus.repository.HarvestPoolRepository;
import com.agrinexus.repository.MarketplaceBanRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class HarvestPoolService {

    private final HarvestPoolRepository poolRepository;
    private final HarvestPoolMemberRepository memberRepository;
    private final MarketplaceBanRepository banRepository;

    public HarvestPoolService(HarvestPoolRepository poolRepository,
                              HarvestPoolMemberRepository memberRepository,
                              MarketplaceBanRepository banRepository) {
        this.poolRepository = poolRepository;
        this.memberRepository = memberRepository;
        this.banRepository = banRepository;
    }

    @Transactional
    public HarvestPoolDto createPool(User creator, HarvestPoolCreateRequest req) {
        if (banRepository.existsByUserId(creator.getId())) {
            throw new AccessDeniedException("Your account is restricted from marketplace actions.");
        }
        if (req.getInitialWeightKg() > req.getTruckCapacityKg()) {
            throw new IllegalArgumentException("Initial weight cannot exceed truck capacity.");
        }

        HarvestPool pool = new HarvestPool();
        pool.setCreator(creator);
        pool.setCrop(req.getCrop().trim());
        pool.setMarketName(req.getMarketName().trim());
        pool.setDistrict(req.getDistrict().trim());
        pool.setVillage(req.getVillage().trim());
        pool.setDispatchDate(req.getDispatchDate());
        pool.setVehicleType(req.getVehicleType().trim());
        pool.setTruckCapacityKg(req.getTruckCapacityKg());
        pool.setTotalTransportCostInr(req.getTotalTransportCostInr());
        pool.setCommittedWeightKg(req.getInitialWeightKg());
        pool.setStatus(req.getInitialWeightKg() >= req.getTruckCapacityKg() ? "MATCHED" : "OPEN");
        pool.setNotes(req.getNotes() != null ? req.getNotes().trim() : null);

        HarvestPool saved = poolRepository.save(pool);

        HarvestPoolMember creatorMember = new HarvestPoolMember();
        creatorMember.setPool(saved);
        creatorMember.setUser(creator);
        creatorMember.setWeightKg(req.getInitialWeightKg());
        creatorMember.setEstimatedShareInr(req.getTotalTransportCostInr());
        memberRepository.save(creatorMember);

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<HarvestPoolDto> searchMatchingPools(String district, String market, LocalDate targetDate) {
        List<HarvestPool> pools = poolRepository.findAllByOrderByDispatchDateAscIdDesc().stream()
                .filter(p -> !"CANCELLED".equalsIgnoreCase(p.getStatus()))
                .filter(p -> district == null || district.isBlank()
                        || p.getDistrict().equalsIgnoreCase(district.trim()))
                .filter(p -> market == null || market.isBlank()
                        || p.getMarketName().toLowerCase().contains(market.trim().toLowerCase()))
                .filter(p -> targetDate == null
                        || Math.abs(ChronoUnit.DAYS.between(targetDate, p.getDispatchDate())) <= 3)
                .toList();
        if (pools.isEmpty()) {
            return List.of();
        }
        List<Long> poolIds = pools.stream().map(HarvestPool::getId).toList();
        Map<Long, List<HarvestPoolMember>> membersByPool = memberRepository
                .findByPoolIdInOrderByCreatedAtAsc(poolIds)
                .stream()
                .collect(Collectors.groupingBy(m -> m.getPool().getId()));
        return pools.stream()
                .map(p -> toDto(p, membersByPool.getOrDefault(p.getId(), Collections.emptyList())))
                .toList();
    }

    @Transactional
    public HarvestPoolDto joinPool(User joiner, Long poolId, Double weightKg) {
        if (banRepository.existsByUserId(joiner.getId())) {
            throw new AccessDeniedException("Your account is restricted from marketplace actions.");
        }
        HarvestPool pool = poolRepository.findByIdForUpdate(poolId)
                .orElseThrow(() -> new IllegalArgumentException("Harvest pool not found: " + poolId));

        if ("CANCELLED".equalsIgnoreCase(pool.getStatus()) || "DISPATCHED".equalsIgnoreCase(pool.getStatus())) {
            throw new IllegalStateException("This harvest pool is no longer accepting members.");
        }
        if (memberRepository.findByPoolIdAndUserId(poolId, joiner.getId()).isPresent()) {
            throw new IllegalStateException("You have already joined this harvest pool.");
        }
        double nextCommitted = pool.getCommittedWeightKg() + weightKg;
        if (nextCommitted > pool.getTruckCapacityKg()) {
            throw new IllegalStateException("Requested weight exceeds remaining truck capacity.");
        }

        HarvestPoolMember member = new HarvestPoolMember();
        member.setPool(pool);
        member.setUser(joiner);
        member.setWeightKg(weightKg);
        member.setEstimatedShareInr(0.0);
        memberRepository.save(member);

        pool.setCommittedWeightKg(nextCommitted);
        if (nextCommitted >= pool.getTruckCapacityKg() * 0.9) {
            pool.setStatus("MATCHED");
        }
        recomputeProportionalShares(pool);
        poolRepository.save(pool);
        return toDto(pool);
    }

    /**
     * Recomputes every participant's truck cost proportionally by their committed weight share.
     */
    public void recomputeProportionalShares(HarvestPool pool) {
        List<HarvestPoolMember> members = memberRepository.findByPoolIdOrderByCreatedAtAsc(pool.getId());
        double totalWeight = members.stream().mapToDouble(HarvestPoolMember::getWeightKg).sum();
        if (totalWeight <= 0) return;

        for (HarvestPoolMember m : members) {
            double raw = pool.getTotalTransportCostInr() * (m.getWeightKg() / totalWeight);
            m.setEstimatedShareInr(Math.round(raw * 100.0) / 100.0);
            memberRepository.save(m);
        }
    }

    private HarvestPoolDto toDto(HarvestPool p) {
        return toDto(p, memberRepository.findByPoolIdOrderByCreatedAtAsc(p.getId()));
    }

    private HarvestPoolDto toDto(HarvestPool p, List<HarvestPoolMember> rawMembers) {
        HarvestPoolDto dto = new HarvestPoolDto();
        dto.setId(p.getId());
        dto.setCreatorId(p.getCreator().getId());
        dto.setCreatorName(p.getCreator().getName());
        dto.setCrop(p.getCrop());
        dto.setMarketName(p.getMarketName());
        dto.setDistrict(p.getDistrict());
        dto.setVillage(p.getVillage());
        dto.setDispatchDate(p.getDispatchDate());
        dto.setVehicleType(p.getVehicleType());
        dto.setTruckCapacityKg(p.getTruckCapacityKg());
        dto.setTotalTransportCostInr(p.getTotalTransportCostInr());
        dto.setCommittedWeightKg(p.getCommittedWeightKg());
        dto.setRemainingCapacityKg(Math.max(0.0, Math.round((p.getTruckCapacityKg() - p.getCommittedWeightKg()) * 100.0) / 100.0));
        dto.setStatus(p.getStatus());
        dto.setNotes(p.getNotes());

        List<PoolMemberDto> members = rawMembers.stream().map(m -> {
            PoolMemberDto md = new PoolMemberDto();
            md.setUserId(m.getUser().getId());
            md.setFarmerName(m.getUser().getName());
            md.setWeightKg(m.getWeightKg());
            md.setEstimatedShareInr(m.getEstimatedShareInr());
            return md;
        }).toList();
        dto.setMembers(members);
        return dto;
    }
}
