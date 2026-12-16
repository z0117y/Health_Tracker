package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.UserService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

// Registers UserService and AuthService so every module bundle can use them.
public class Activator implements BundleActivator {

    private ServiceRegistration<AuthService> authReg;
    private ServiceRegistration<UserService> userReg;

    @Override
    public void start(BundleContext context) {
        UserStore store = new UserStore();
        PasswordHasher hasher = new PasswordHasher();
        AuthServiceImpl auth = new AuthServiceImpl(store, hasher);
        UserServiceImpl users = new UserServiceImpl(store, hasher, auth);
        users.createDefaultAdmin();

        authReg = context.registerService(AuthService.class, auth, null);
        userReg = context.registerService(UserService.class, users, null);
        System.out.println("[core-impl] UserService and AuthService registered");
    }

    @Override
    public void stop(BundleContext context) {
        userReg.unregister();
        authReg.unregister();
    }
}
