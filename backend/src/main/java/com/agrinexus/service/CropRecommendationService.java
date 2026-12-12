package com.agrinexus.service;

import com.agrinexus.dto.CropRecommendationRequest;
import com.agrinexus.dto.CropRecommendationResponse;
import com.agrinexus.entity.CropRecommendation;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropRecommendationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CropRecommendationService {

    private final CropRecommendationRepository cropRecommendationRepository;
    private final AgronomicRuleEngine agronomicRuleEngine;

    public CropRecommendationService(CropRecommendationRepository cropRecommendationRepository) {
        this(cropRecommendationRepository, new AgronomicRuleEngine());
    }

    @Autowired
    public CropRecommendationService(CropRecommendationRepository cropRecommendationRepository,
                                     AgronomicRuleEngine agronomicRuleEngine) {
        this.cropRecommendationRepository = cropRecommendationRepository;
        this.agronomicRuleEngine = agronomicRuleEngine;
    }

    public CropRecommendationResponse processRecommendation(User user, CropRecommendationRequest req) {
        AgronomicRuleEngine.AgronomicResult result = agronomicRuleEngine.evaluate(
                req.getNitrogen(),
                req.getPhosphorus(),
                req.getPotassium(),
                req.getTemperature(),
                req.getHumidity(),
                req.getPh(),
                req.getRainfall()
        );

        CropRecommendation entity = new CropRecommendation();
        entity.setUser(user);
        entity.setSoilType(req.getSoilType());
        entity.setNitrogen(req.getNitrogen());
        entity.setPhosphorus(req.getPhosphorus());
        entity.setPotassium(req.getPotassium());
        entity.setTemperature(req.getTemperature());
        entity.setHumidity(req.getHumidity());
        entity.setPh(req.getPh());
        entity.setRainfall(req.getRainfall());
        entity.setLocation(req.getLocation());
        entity.setSeason(req.getSeason());

        entity.setRecommendedCrop(result.crop());
        entity.setConfidenceScore(result.confidence());
        entity.setReason(result.reason());
        entity.setGuidance(result.guidance());

        CropRecommendation saved = cropRecommendationRepository.save(entity);

        return new CropRecommendationResponse(
                saved.getId(),
                saved.getRecommendedCrop(),
                saved.getConfidenceScore(),
                saved.getReason(),
                saved.getGuidance(),
                "AGRONOMIC_RULE_ENGINE"
        );
    }

    public List<CropRecommendation> getRecommendations(User user) {
        return cropRecommendationRepository.findByUser(user);
    }

    public Page<CropRecommendation> getRecommendations(User user, Pageable pageable) {
        return cropRecommendationRepository.findByUser(user, pageable);
    }
}