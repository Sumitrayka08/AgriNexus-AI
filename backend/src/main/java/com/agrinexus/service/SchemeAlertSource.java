package com.agrinexus.service;

import com.agrinexus.dto.AlertDtos.AlertItem;
import com.agrinexus.entity.User;

import java.util.List;

/**
 * Extension point implemented once government scheme deadlines exist in Phase H.
 */
public interface SchemeAlertSource {
    List<AlertItem> buildUpcomingSchemeAlerts(User user, String lang);
}
