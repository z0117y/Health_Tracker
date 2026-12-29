package com.healthtracker.api.dto.workout;

// Body of POST /api/workout/routines/{id}/assign (UC3.4)
public record AssignRequest(Long memberId) {
}
