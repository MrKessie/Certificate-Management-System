package com.cms.Service;

import com.cms.Model.User;
import com.cms.Model.UserActivity;
import com.cms.Repository.UserActivityRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserActivityService {

    @Autowired
    private UserActivityRepository userActivityRepository;
    @Transactional
    // Handles log Activity.
    public void logActivity(User user, String action, String details) {
        UserActivity activity = new UserActivity();
        activity.setUser(user);
        activity.setAction(action);
        activity.setDetails(details);
        activity.setTimestamp(LocalDateTime.now());

        userActivityRepository.save(activity);
    }
    // Handles user Activity List.
    public List<UserActivity> userActivityList() {
        return userActivityRepository.findAll();
    }
    // Gets Activities Within Date Range.
    public List<UserActivity> getActivitiesWithinDateRange(LocalDate fromDate, LocalDate toDate) {
        return userActivityRepository.findByTimestampBetween(fromDate.atStartOfDay(), toDate.atTime(23, 59, 59));
    }
}
