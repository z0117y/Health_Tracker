package com.healthtracker.osgi.core.impl;

// Simulated email: it prints the message in the console instead of sending it
public class EmailSender {

    public void send(String to, String subject, String body) {
        System.out.println("----- SIMULATED EMAIL -----\nTo: " + to + "\nSubject: " + subject + "\n\n" + body
                + "\n---------------------------");
    }
}
