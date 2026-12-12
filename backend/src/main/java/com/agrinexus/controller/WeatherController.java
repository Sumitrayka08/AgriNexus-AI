package com.agrinexus.controller;

import com.agrinexus.dto.WeatherResponse;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.FarmService;
import com.agrinexus.service.WeatherService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherService weatherService;
    private final FarmService farmService;
    private final UserRepository userRepository;

    public WeatherController(WeatherService weatherService, FarmService farmService, UserRepository userRepository) {
        this.weatherService = weatherService;
        this.farmService = farmService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<WeatherResponse> getWeatherForFarm(Authentication authentication,
                                                             @RequestParam Long farmId) {
        User user = getCurrentUser(authentication);
        Farm farm = farmService.getFarmByIdAndUser(farmId, user);
        return ResponseEntity.ok(weatherService.getWeatherForFarm(farm));
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
