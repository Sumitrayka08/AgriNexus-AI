package com.agrinexus.service;

import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.FarmerProfile;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final FarmRepository farmRepository;
    private final CropRepository cropRepository;
    private final CropImageAnalysisRepository imageAnalysisRepository;
    private final ExpertQueryRepository queryRepository;
    private final KnowledgeDocumentRepository documentRepository;

    public AdminService(
            UserRepository userRepository,
            FarmerProfileRepository farmerProfileRepository,
            FarmRepository farmRepository,
            CropRepository cropRepository,
            CropImageAnalysisRepository imageAnalysisRepository,
            ExpertQueryRepository queryRepository,
            KnowledgeDocumentRepository documentRepository) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.farmRepository = farmRepository;
        this.cropRepository = cropRepository;
        this.imageAnalysisRepository = imageAnalysisRepository;
        this.queryRepository = queryRepository;
        this.documentRepository = documentRepository;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Page<User> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public List<User> getUsersByRole(Role role) {
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == role)
                .toList();
    }

    public Page<User> getUsersByRole(Role role, Pageable pageable) {
        return userRepository.findByRole(role, pageable);
    }

    @Transactional
    public User updateUserRole(Long userId, Role newRole) {
        return updateUserRole(userId, newRole, null);
    }

    @Transactional
    public User updateUserRole(Long userId, Role newRole, String actorEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));

        if (user.getRole() == Role.ADMIN && newRole != Role.ADMIN) {
            if (actorEmail != null && user.getEmail().equalsIgnoreCase(actorEmail.trim())) {
                throw new IllegalArgumentException("Administrators cannot demote their own account");
            }
            if (userRepository.countByRole(Role.ADMIN) <= 1) {
                throw new IllegalArgumentException("Cannot remove ADMIN role from the last remaining administrator");
            }
        }

        user.setRole(newRole);
        User savedUser = userRepository.save(user);

        if (newRole == Role.FARMER && !farmerProfileRepository.existsByUser(savedUser)) {
            FarmerProfile profile = new FarmerProfile();
            profile.setUser(savedUser);
            profile.setLocation("");
            farmerProfileRepository.save(profile);
        }

        return savedUser;
    }

    public Map<String, Object> getAnalytics() {
        List<User> allUsers = userRepository.findAll();
        long totalFarmers = allUsers.stream().filter(u -> u.getRole() == Role.FARMER).count();
        long totalExperts = allUsers.stream().filter(u -> u.getRole() == Role.EXPERT).count();
        long totalAdmins = allUsers.stream().filter(u -> u.getRole() == Role.ADMIN).count();

        long totalFarms = farmRepository.count();
        long totalCrops = cropRepository.count();
        long totalAnalyses = imageAnalysisRepository.count();
        long totalQueries = queryRepository.count();
        long pendingQueries = queryRepository.findByStatusOrderByCreatedAtDesc("PENDING").size();
        long answeredQueries = queryRepository.findByStatusOrderByCreatedAtDesc("ANSWERED").size();
        long totalKnowledgeDocs = documentRepository.count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", allUsers.size());
        stats.put("totalFarmers", totalFarmers);
        stats.put("totalExperts", totalExperts);
        stats.put("totalAdmins", totalAdmins);
        stats.put("totalFarms", totalFarms);
        stats.put("totalCrops", totalCrops);
        stats.put("totalAnalyses", totalAnalyses);
        stats.put("totalQueries", totalQueries);
        stats.put("pendingQueries", pendingQueries);
        stats.put("answeredQueries", answeredQueries);
        stats.put("totalKnowledgeDocuments", totalKnowledgeDocs);

        stats.put("usersByRole", List.of(
                Map.of("role", "FARMER", "count", totalFarmers),
                Map.of("role", "EXPERT", "count", totalExperts),
                Map.of("role", "ADMIN", "count", totalAdmins)
        ));

        List<CropImageAnalysis> allAnalyses = imageAnalysisRepository.findAll();
        DateTimeFormatter dayFmt = DateTimeFormatter.ISO_LOCAL_DATE;

        Map<String, Long> perDayMap = new TreeMap<>();
        Map<String, Long> diseaseCounts = new HashMap<>();
        for (CropImageAnalysis analysis : allAnalyses) {
            if (analysis.getCreatedAt() != null) {
                String day = analysis.getCreatedAt().toLocalDate().format(dayFmt);
                perDayMap.merge(day, 1L, Long::sum);
            }
            if (analysis.getDisease() != null && !analysis.getDisease().isBlank()) {
                diseaseCounts.merge(analysis.getDisease(), 1L, Long::sum);
            }
        }

        List<Map<String, Object>> analysesPerDay = perDayMap.entrySet().stream()
                .map(e -> Map.<String, Object>of("date", e.getKey(), "count", e.getValue()))
                .toList();

        List<Map<String, Object>> topDiseases = diseaseCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(8)
                .map(e -> Map.<String, Object>of(
                        "disease", e.getKey().replace("_", " "),
                        "rawDisease", e.getKey(),
                        "count", e.getValue()
                ))
                .collect(Collectors.toList());

        stats.put("analysesPerDay", analysesPerDay);
        stats.put("topDiseases", topDiseases);

        return stats;
    }
}

