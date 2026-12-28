package com.healthtracker.api.workout.logic;

// How the last 3 sessions of an exercise are going (UC3.6).
public enum Trend {
    NOT_ENOUGH_DATA,
    PROGRESSING,
    PLATEAU,
    DECLINING
}
