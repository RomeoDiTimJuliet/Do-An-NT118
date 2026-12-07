package com.studyy.meeting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MeetingBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(MeetingBackendApplication.class, args);
    }
}
