package com.healthtracker.osgi.nutrition.impl;

import com.healthtracker.osgi.nutrition.api.AllergenCheckerService;
import com.healthtracker.osgi.nutrition.api.NutritionCalculatorService;
import com.healthtracker.osgi.nutrition.api.NutritionService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

// Runs when the bundle starts and stops in Felix.
// On start it registers the three Module 4 services in the OSGi service registry,
// so other bundles (the shell commands, or other modules) can find and use them.
public class Activator implements BundleActivator {

    private ServiceRegistration<NutritionCalculatorService> calculatorReg;
    private ServiceRegistration<AllergenCheckerService> checkerReg;
    private ServiceRegistration<NutritionService> nutritionReg;

    @Override
    public void start(BundleContext context) {
        NutritionCalculator calculator = new NutritionCalculator();
        AllergenChecker checker = new AllergenChecker();

        calculatorReg = context.registerService(NutritionCalculatorService.class, calculator, null);
        checkerReg = context.registerService(AllergenCheckerService.class, checker, null);
        nutritionReg = context.registerService(NutritionService.class,
                new NutritionServiceImpl(calculator, checker), null);

        System.out.println("[nutrition-impl] Nutrition services registered (20 foods loaded)");
    }

    @Override
    public void stop(BundleContext context) {
        nutritionReg.unregister();
        checkerReg.unregister();
        calculatorReg.unregister();
        System.out.println("[nutrition-impl] Nutrition services removed");
    }
}
