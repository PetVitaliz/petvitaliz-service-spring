package com.petvitaliz.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OverdueAppointmentJob {

    private final AppointmentService appointmentService;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        run();
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "America/Sao_Paulo")
    public void nightly() {
        run();
    }

    private void run() {
        try {
            appointmentService.cancelOverdue();
        } catch (RuntimeException e) {
            log.warn("Could not cancel overdue appointments", e);
        }
    }
}
