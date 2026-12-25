package com.healthtracker.api;

import com.healthtracker.api.profile.logic.ActivityLevel;
import com.healthtracker.api.profile.logic.BodyCalculator;
import com.healthtracker.api.profile.logic.Gender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Expected values are worked out by hand from the formulas
class BodyCalculatorTest {
    private final BodyCalculator calculator = new BodyCalculator();

    @Test
    void bmiIsWeightOverHeightSquared() {
        assertEquals(22.9, calculator.bmi(70, 175)); // 70 / 3.0625 = 22.857
    }

    @ParameterizedTest
    @CsvSource({"18.4,UNDERWEIGHT", "18.5,NORMAL", "24.9,NORMAL", "25.0,OVERWEIGHT", "29.9,OVERWEIGHT", "30.0,OBESE"})
    void bmiGroupsChangeAtTheLimits(double bmi, String expected) {
        assertEquals(expected, calculator.bmiCategory(bmi));
    }

    @Test
    void bmrUsesTheFormulaForEachGender() {
        assertEquals(1674, calculator.bmr(70, 175, 25, Gender.MALE));   // 700 + 1093.75 - 125 + 5 = 1673.75
        assertEquals(1508, calculator.bmr(70, 175, 25, Gender.FEMALE)); // 700 + 1093.75 - 125 - 161 = 1507.75
    }

    @ParameterizedTest
    @CsvSource({"SEDENTARY,2009", "LIGHT,2301", "MODERATE,2594", "ACTIVE,2887", "VERY_ACTIVE,3180"})
    void tdeeMultipliesBmrByTheActivityFactor(ActivityLevel level, int expected) {
        assertEquals(expected, calculator.tdee(70, 175, 25, Gender.MALE, level)); // 1673.75 x factor
    }
}
