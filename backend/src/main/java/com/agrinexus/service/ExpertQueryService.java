package com.agrinexus.service;

import com.agrinexus.entity.ExpertQuery;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.ExpertQueryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ExpertQueryService {

    private final ExpertQueryRepository expertQueryRepository;

    public ExpertQueryService(ExpertQueryRepository expertQueryRepository) {
        this.expertQueryRepository = expertQueryRepository;
    }

    public ExpertQuery createQuery(User farmer, String question) {
        if (question == null || question.trim().isEmpty()) {
            throw new IllegalArgumentException("Question text is required");
        }
        ExpertQuery query = new ExpertQuery(farmer, question.trim());
        return expertQueryRepository.save(query);
    }

    public List<ExpertQuery> getFarmerQueries(User farmer) {
        return expertQueryRepository.findByFarmerOrderByCreatedAtDesc(farmer);
    }

    public Page<ExpertQuery> getFarmerQueries(User farmer, Pageable pageable) {
        return expertQueryRepository.findByFarmer(farmer, pageable);
    }

    public List<ExpertQuery> getAvailableQueries() {
        return expertQueryRepository.findByStatusOrderByCreatedAtDesc("PENDING");
    }

    public Page<ExpertQuery> getAvailableQueries(Pageable pageable) {
        return expertQueryRepository.findByStatus("PENDING", pageable);
    }

    public List<ExpertQuery> getAllQueries() {
        return expertQueryRepository.findAllByOrderByCreatedAtDesc();
    }

    public Page<ExpertQuery> getAllQueries(Pageable pageable) {
        return expertQueryRepository.findAll(pageable);
    }

    public ExpertQuery getQueryById(Long id) {
        return expertQueryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Expert query not found with id: " + id));
    }

    public ExpertQuery getQueryByIdForUser(Long id, User user) {
        ExpertQuery query = getQueryById(id);
        if (user.getRole() == Role.FARMER && !query.getFarmer().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have permission to access this query");
        }
        return query;
    }

    public ExpertQuery respondToQuery(Long id, User expert, String responseText) {
        if (responseText == null || responseText.trim().isEmpty()) {
            throw new IllegalArgumentException("Response text is required");
        }
        ExpertQuery query = getQueryById(id);
        query.setExpert(expert);
        query.setResponse(responseText.trim());
        query.setStatus("ANSWERED");
        return expertQueryRepository.save(query);
    }

    public ExpertQuery updateStatus(Long id, String status) {
        ExpertQuery query = getQueryById(id);
        query.setStatus(status.toUpperCase());
        return expertQueryRepository.save(query);
    }
}