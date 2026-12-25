package com.healthtracker.api.dto.profile;

import com.healthtracker.api.dto.account.UserView;

import java.util.List;

// UC1.5. A member gets biometrics and progress (null until filled in). A coach gets their assigned members.
public record ProfileOverview(UserView user, BiometricsView biometrics, WeightProgress progress,
                              List<ProfileOverview> members) {
}
