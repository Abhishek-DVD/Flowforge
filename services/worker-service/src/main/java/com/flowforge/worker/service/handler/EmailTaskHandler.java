package com.flowforge.worker.service.handler;

import java.util.Map;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.flowforge.worker.dto.TaskCommand;

@Component
public class EmailTaskHandler implements TaskHandler {

    private final JavaMailSender mailSender;

    public EmailTaskHandler(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public String getSupportedType() {
        return "EMAIL";
    }

    @Override
    public Map<String, Object> execute(TaskCommand command) {

        Map<String, Object> config = command.configuration();

        String to = (String) config.get("to");
        String subject = (String) config.getOrDefault("subject", "FlowForge Notification");
        String body = (String) config.get("body");

        if (to == null || to.isBlank() || body == null || body.isBlank()) {
            throw new IllegalArgumentException(
                "Email recipient and body are required"
            );
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);

        mailSender.send(message);

        return Map.of(
            "status", "SUCCESS",
            "recipient", to,
            "message", "Email sent successfully"
        );
    }
}
