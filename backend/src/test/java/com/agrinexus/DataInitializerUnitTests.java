package com.agrinexus;

import com.agrinexus.config.DataInitializer;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.KnowledgeBaseService;
import com.agrinexus.service.UserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DataInitializerUnitTests {

    @Test
    void prodProfileSeedsOnlyAdminAndRagIgnoringDemoUserPasswords() {
        UserRepository userRepo = mock(UserRepository.class);
        UserService userService = mock(UserService.class);
        KnowledgeBaseService kbService = mock(KnowledgeBaseService.class);
        MockEnvironment env = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        env.setActiveProfiles("prod");

        when(userRepo.existsByEmail(anyString())).thenReturn(false);
        when(kbService.getAllDocuments()).thenReturn(Collections.emptyList());

        DataInitializer initializer = new DataInitializer(
                userRepo, userService, kbService, new BCryptPasswordEncoder(), env
        );
        ReflectionTestUtils.setField(initializer, "adminPassword", "StrongProdAdmin123!");
        ReflectionTestUtils.setField(initializer, "expertPassword", "REDACTED");
        ReflectionTestUtils.setField(initializer, "farmerPassword", "REDACTED");
        ReflectionTestUtils.setField(initializer, "seedDemoUsers", false);

        initializer.run();

        ArgumentCaptor<User> savedUserCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepo, times(1)).save(savedUserCaptor.capture());
        assertEquals("admin@agrinexus.com", savedUserCaptor.getValue().getEmail());
        assertEquals(Role.ADMIN, savedUserCaptor.getValue().getRole());

        verify(userService, never()).registerUser(anyString(), anyString(), anyString(), anyString());
        verify(kbService, times(4)).addDocument(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void seedDemoUsersFlagEnablesExpertAndFarmerOutsideDevProfile() {
        UserRepository userRepo = mock(UserRepository.class);
        UserService userService = mock(UserService.class);
        KnowledgeBaseService kbService = mock(KnowledgeBaseService.class);
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");

        when(userRepo.existsByEmail(anyString())).thenReturn(false);
        when(kbService.getAllDocuments()).thenReturn(Collections.emptyList());

        DataInitializer initializer = new DataInitializer(
                userRepo, userService, kbService, new BCryptPasswordEncoder(), env
        );
        ReflectionTestUtils.setField(initializer, "adminPassword", "StrongProdAdmin123!");
        ReflectionTestUtils.setField(initializer, "expertPassword", "REDACTED");
        ReflectionTestUtils.setField(initializer, "farmerPassword", "REDACTED");
        ReflectionTestUtils.setField(initializer, "seedDemoUsers", true);

        initializer.run();

        verify(userRepo, times(2)).save(any(User.class));
        verify(userService, times(1)).registerUser("Suresh Kumar", "farmer@agrinexus.com", "REDACTED", "FARMER");
    }
}
