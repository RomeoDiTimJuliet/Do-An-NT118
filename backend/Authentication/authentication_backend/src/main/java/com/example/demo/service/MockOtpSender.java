package com.example.demo.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class MockOtpSender implements OtpSender {

    @Override
    public void send(String phoneNumber, String otp) {

        System.out.println(
                "[DEV OTP] Phone: " + phoneNumber
                        + " | OTP: " + otp
        );
    }
}
