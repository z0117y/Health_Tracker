package com.healthtracker.osgi.profile.api;

import com.healthtracker.osgi.core.api.User;

import java.util.List;

// UC1.5. A member gets biometrics and progress (null until filled in). A coach gets their assigned members.
public record ProfileOverview(User user, Biometrics biometrics, WeightProgress progress,
                              List<ProfileOverview> members) {
}
