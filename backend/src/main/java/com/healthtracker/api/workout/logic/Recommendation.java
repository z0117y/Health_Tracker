package com.healthtracker.api.workout.logic;

import java.util.List;

// Answer of the recommender (UC3.7). When the list is empty, message says why.
public record Recommendation(boolean restDay, String message, List<RecommendedDay> days) {
}
