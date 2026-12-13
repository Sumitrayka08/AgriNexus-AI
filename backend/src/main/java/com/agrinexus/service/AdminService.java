package com.agrinexus.service;

import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.FarmerProfile;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.ScanFeedback;
import com.agrinexus.entity.User;
import com.agrinexus.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final UserRepository userRepository;
    private final FarmerProfileRepository farmerProfileRepository;
    private final FarmRepository farmRepository;
    private final CropRepository cropRepository;
    private final CropImageAnalysisRepository imageAnalysisRepository;
    private final ExpertQueryRepository queryRepository;
    private final KnowledgeDocumentRepository documentRepository;
    private final ScanFeedbackRepository scanFeedbackRepository;
    private final ObjectMapper objectMapper;
    private final String evalReportPath;

    @Autowired
    public AdminService(
            UserRepository userRepository,
            FarmerProfileRepository farmerProfileRepository,
            FarmRepository farmRepository,
            CropRepository cropRepository,
            CropImageAnalysisRepository imageAnalysisRepository,
            ExpertQueryRepository queryRepository,
            KnowledgeDocumentRepository documentRepository,
            ScanFeedbackRepository scanFeedbackRepository,
            ObjectMapper objectMapper,
            @Value("${ai.eval.report-path:../ai-services/eval_report.json}") String evalReportPath) {
        this.userRepository = userRepository;
        this.farmerProfileRepository = farmerProfileRepository;
        this.farmRepository = farmRepository;
        this.cropRepository = cropRepository;
        this.imageAnalysisRepository = imageAnalysisRepository;
        this.queryRepository = queryRepository;
        this.documentRepository = documentRepository;
        this.scanFeedbackRepository = scanFeedbackRepository;
        this.objectMapper = objectMapper;
        this.evalReportPath = evalReportPath;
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

    public Map<String, Object> getModelEvaluationReport() {
        long correctCount = scanFeedbackRepository.countByIsCorrectTrue();
        long incorrectCount = scanFeedbackRepository.countByIsCorrectFalse();
        long totalFeedback = correctCount + incorrectCount;
        Double agreementRate = totalFeedback > 0
                ? Math.round((correctCount * 10000.0) / totalFeedback) / 100.0
                : null;

        List<ScanFeedback> recent = scanFeedbackRepository.findTop20ByOrderByUpdatedAtDesc();
        List<Map<String, Object>> recentFeedback = recent.stream()
                .map(fb -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", fb.getId());
                    row.put("analysisId", fb.getAnalysis() != null ? fb.getAnalysis().getId() : null);
                    row.put("predictedDisease", fb.getAnalysis() != null ? fb.getAnalysis().getDisease() : null);
                    row.put("selectedCrop", fb.getAnalysis() != null ? fb.getAnalysis().getSelectedCrop() : null);
                    row.put("isCorrect", fb.getIsCorrect());
                    row.put("actualDisease", fb.getActualDisease());
                    row.put("updatedAt", fb.getUpdatedAt());
                    return row;
                })
                .toList();

        Map<String, Object> offlineEvaluation = loadOfflineEvalReport();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalFeedback", totalFeedback);
        result.put("correctCount", correctCount);
        result.put("incorrectCount", incorrectCount);
        result.put("agreementRate", agreementRate);
        result.put("recentFeedback", recentFeedback);
        result.put("offlineEvaluationAvailable", offlineEvaluation != null);
        result.put("offlineEvaluation", offlineEvaluation);
        return result;
    }

    private Map<String, Object> loadOfflineEvalReport() {
        if (evalReportPath == null || evalReportPath.isBlank()) {
            return null;
        }
        try {
            Path path = Paths.get(evalReportPath).normalize();
            if (!Files.isRegularFile(path)) {
                return null;
            }
            String json = Files.readString(path);
            if (json.isBlank()) {
                return null;
            }
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            log.warn("Could not read offline evaluation report at {}: {}", evalReportPath, ex.getMessage());
            return null;
        }
    }
}

