package com.activityhub.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Async;

@Component
public class EmailUtil {

    @Autowired
    private JavaMailSender mailSender;

    @Async
    public void sendVerificationOtp(String to, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("ActivityHub - Email Verification OTP");
        message.setText("Your verification OTP for ActivityHub is: " + otp + "\nThis will expire in 5 minutes.");
        mailSender.send(message);
    }
    
    @Async
    public void sendPasswordResetOtp(String to, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("ActivityHub - Password Reset OTP");
        message.setText(
            "Hello,\n\n" +
            "You have requested to reset your ActivityHub password.\n\n" +
            "Your Password Reset OTP is: " + otp + "\n\n" +
            "This OTP will expire in 10 minutes.\n\n" +
            "If you did not request a password reset, please ignore this email.\n\n" +
            "Best regards,\nActivityHub Team"
        );
        mailSender.send(message);
    }

    @Async
    public void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
