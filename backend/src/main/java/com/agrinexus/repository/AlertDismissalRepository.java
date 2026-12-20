package com.agrinexus.repository;

import com.agrinexus.entity.AlertDismissal;
import com.agrinexus.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertDismissalRepository extends JpaRepository<AlertDismissal, Long> {

    List<AlertDismissal> findByUser(User user);

    Optional<AlertDismissal> findByUserAndAlertKey(User user, String alertKey);
}
