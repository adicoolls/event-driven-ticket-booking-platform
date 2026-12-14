package com.ticketbooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication 
// NEW: Activate booking, payment, and refund reconciliation.
@EnableScheduling
public class TicketBookingApplication {
    public static void main(String[] args){
        SpringApplication.run(TicketBookingApplication.class,args);
    }
}
