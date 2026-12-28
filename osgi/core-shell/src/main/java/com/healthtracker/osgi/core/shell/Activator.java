package com.healthtracker.osgi.core.shell;

import com.healthtracker.osgi.core.api.AuditService;
import com.healthtracker.osgi.core.api.AuthService;
import com.healthtracker.osgi.core.api.UserService;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.util.tracker.ServiceTracker;

import java.util.Hashtable;

// Adds the ht:* commands (register, login, users...) to the Gogo shell.
public class Activator implements BundleActivator {

    private ServiceTracker<AuthService, AuthService> authTracker;
    private ServiceTracker<UserService, UserService> userTracker;
    private ServiceTracker<AuditService, AuditService> auditTracker;

    @Override
    public void start(BundleContext context) {
        authTracker = new ServiceTracker<>(context, AuthService.class, null);
        userTracker = new ServiceTracker<>(context, UserService.class, null);
        auditTracker = new ServiceTracker<>(context, AuditService.class, null);
        authTracker.open();
        userTracker.open();
        auditTracker.open();

        Hashtable<String, Object> props = new Hashtable<>();
        props.put("osgi.command.scope", "ht");
        props.put("osgi.command.function", CoreCommands.FUNCTIONS);
        context.registerService(Object.class, new CoreCommands(authTracker, userTracker, auditTracker), props);
        System.out.println("[core-shell] Type 'ht:usage' to see the login and user commands");
    }

    @Override
    public void stop(BundleContext context) {
        authTracker.close();
        userTracker.close();
        auditTracker.close();
    }
}
