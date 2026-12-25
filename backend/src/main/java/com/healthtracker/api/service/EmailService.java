package com.healthtracker.api.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

// Simulated email: it prints the message in the backend console instead of sending it.
@Slf4j
@Service
public class EmailService {

    public void send(String to, String subject, String body) {
        log.info("\n----- SIMULATED EMAIL -----\nTo: {}\nSubject: {}\n\n{}\n---------------------------", to, subject, body);
    }
}
