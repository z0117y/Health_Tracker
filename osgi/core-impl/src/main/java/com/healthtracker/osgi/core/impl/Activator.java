package com.healthtracker.osgi.core.impl;

import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.UserService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

// Registers UserService, AuthService and AuditService so every module bundle can use them.
public class Activator implements BundleActivator {

    private ServiceRegistration<AuthService> authReg;
    private ServiceRegistration<UserService> userReg;
    private ServiceRegistration<AuditService> auditReg;

    @Override
    public void start(BundleContext context) {
        UserStore store = new UserStore();
        PasswordHasher hasher = new PasswordHasher();
        AuditServiceImpl audit = new AuditServiceImpl();
        AuthServiceImpl auth = new AuthServiceImpl(store, hasher, audit, new EmailSender());
        audit.setAuth(auth);
        UserServiceImpl users = new UserServiceImpl(store, hasher, auth, audit);
        users.createDefaultAdmin();

        authReg = context.registerService(AuthService.class, auth, null);
        userReg = context.registerService(UserService.class, users, null);
        auditReg = context.registerService(AuditService.class, audit, null);
        System.out.println("[core-impl] UserService, AuthService and AuditService registered");
    }

    @Override
    public void stop(BundleContext context) {
        auditReg.unregister();
        userReg.unregister();
        authReg.unregister();
    }
}
