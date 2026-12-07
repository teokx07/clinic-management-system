
package com.clinic.management.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    @Value("${clinic.app.base-url:http://localhost:8080}")
    private String baseUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendPatientVerificationEmail(
            String recipientEmail,
            String rawToken,
            LocalDateTime expiresAt
    ) {
        validateEmailDetails(recipientEmail, rawToken, expiresAt);

        String verificationUrl = buildUrl(
                "/verify-email",
                rawToken
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Verify Your Clinic Account");

        message.setText(
                "Hello,\n\n"
                        + "Thank you for registering with our clinic.\n\n"
                        + "Please verify your email address by clicking the link below:\n\n"
                        + verificationUrl
                        + "\n\n"
                        + "This link is valid for a limited time. Please use it as soon as possible.\n\n"
                        + "If you did not create this account, please ignore this email.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendPatientAccountLinkingEmail(
            String recipientEmail,
            String rawToken,
            LocalDateTime expiresAt
    ) {
        validateEmailDetails(recipientEmail, rawToken, expiresAt);

        String linkingUrl = buildUrl(
                "/link-patient-account/verify",
                rawToken
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Complete Your Clinic Patient Account Linking");

        message.setText(
                "Hello,\n\n"
                        + "A request was made to link an existing clinic patient profile "
                        + "to an online account using this email address.\n\n"
                        + "To verify your email address and create your online account, "
                        + "please click the link below:\n\n"
                        + linkingUrl
                        + "\n\n"
                        + "This link is valid for a limited time. Please use it as soon as possible.\n\n"
                        + "If you did not request this, please ignore this email. "
                        + "No account will be linked unless the verification process is completed.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendPasswordResetEmail(
            String recipientEmail,
            String rawToken,
            LocalDateTime expiresAt
    ) {
        validateEmailDetails(recipientEmail, rawToken, expiresAt);

        String resetUrl = buildUrl(
                "/reset-password",
                rawToken
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Reset Your Clinic Account Password");

        message.setText(
                "Hello,\n\n"
                        + "We received a request to reset your clinic account password.\n\n"
                        + "Click the link below to create a new password:\n\n"
                        + resetUrl
                        + "\n\n"
                        + "This link is valid for a limited time. Please use it as soon as possible.\n\n"
                        + "If you did not request a password reset, please ignore this email.\n\n"
                        + "Your existing password will remain unchanged unless you successfully complete the reset.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendEmailChangeVerificationEmail(
            String recipientEmail,
            String rawToken,
            LocalDateTime expiresAt
    ) {
        validateEmailDetails(recipientEmail, rawToken, expiresAt);

        String verificationUrl = buildUrl(
                "/verify-email-change",
                rawToken
        );

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Verify Your New Clinic Account Email");

        message.setText(
                "Hello,\n\n"
                        + "A request was made to change the email address "
                        + "associated with your clinic account.\n\n"
                        + "Please verify ownership of this new email address "
                        + "by clicking the link below:\n\n"
                        + verificationUrl
                        + "\n\n"
                        + "This link is valid for a limited time. Please use it as soon as possible.\n\n"
                        + "Your existing email address will remain unchanged "
                        + "until verification is completed.\n\n"
                        + "If you did not request this change, please ignore "
                        + "this email and your existing email address will remain unchanged.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendAppointmentBookedEmail(
            String recipientEmail,
            String patientName,
            String doctorName,
            String branchName,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            String visitType
    ) {
        if (recipientEmail == null || recipientEmail.isBlank()
                || patientName == null
                || doctorName == null
                || branchName == null
                || appointmentDate == null
                || startTime == null
                || endTime == null
                || visitType == null) {
            throw new IllegalArgumentException(
                    "Appointment email details are required."
            );
        }

        DateTimeFormatter dateFormatter =
                DateTimeFormatter.ofPattern("dd MMMM yyyy");

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("hh:mm a");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Your Clinic Appointment Is Confirmed");

        message.setText(
                "Hello " + patientName + ",\n\n"
                        + "Your clinic appointment has been successfully booked and confirmed.\n\n"
                        + "Appointment Details:\n"
                        + "Doctor: " + doctorName + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Date: " + appointmentDate.format(dateFormatter) + "\n"
                        + "Time: " + startTime.format(timeFormatter)
                        + " - " + endTime.format(timeFormatter) + "\n"
                        + "Visit Type: " + visitType + "\n\n"
                        + "Please arrive on time for your appointment.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendAppointmentCancelledEmail(
            String recipientEmail,
            String patientName,
            String doctorName,
            String branchName,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            String visitType,
            String cancellationReason
    ) {
        if (recipientEmail == null || recipientEmail.isBlank()
                || patientName == null
                || doctorName == null
                || branchName == null
                || appointmentDate == null
                || startTime == null
                || endTime == null
                || visitType == null) {
            throw new IllegalArgumentException(
                    "Appointment cancellation email details are required."
            );
        }

        DateTimeFormatter dateFormatter =
                DateTimeFormatter.ofPattern("dd MMMM yyyy");

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("hh:mm a");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Your Clinic Appointment Has Been Cancelled");

        message.setText(
                "Hello " + patientName + ",\n\n"
                        + "Your clinic appointment has been cancelled.\n\n"
                        + "Appointment Details:\n"
                        + "Doctor: " + doctorName + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Date: " + appointmentDate.format(dateFormatter) + "\n"
                        + "Time: " + startTime.format(timeFormatter)
                        + " - " + endTime.format(timeFormatter) + "\n"
                        + "Visit Type: " + visitType + "\n"
                        + "Cancellation Reason: "
                        + (cancellationReason == null
                        || cancellationReason.isBlank()
                        ? "Not specified"
                        : cancellationReason) + "\n\n"
                        + "If you still require an appointment, "
                        + "please make a new booking.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendAppointmentRescheduledEmail(
            String recipientEmail,
            String patientName,
            String doctorName,
            String branchName,
            LocalDate oldAppointmentDate,
            LocalTime oldStartTime,
            LocalTime oldEndTime,
            LocalDate newAppointmentDate,
            LocalTime newStartTime,
            LocalTime newEndTime,
            String visitType
    ) {
        if (recipientEmail == null || recipientEmail.isBlank()
                || patientName == null
                || doctorName == null
                || branchName == null
                || oldAppointmentDate == null
                || oldStartTime == null
                || oldEndTime == null
                || newAppointmentDate == null
                || newStartTime == null
                || newEndTime == null
                || visitType == null) {
            throw new IllegalArgumentException(
                    "Appointment rescheduling email details are required."
            );
        }

        DateTimeFormatter dateFormatter =
                DateTimeFormatter.ofPattern("dd MMMM yyyy");

        DateTimeFormatter timeFormatter =
                DateTimeFormatter.ofPattern("hh:mm a");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Your Clinic Appointment Has Been Rescheduled");

        message.setText(
                "Hello " + patientName + ",\n\n"
                        + "Your clinic appointment has been successfully rescheduled.\n\n"
                        + "Appointment Details:\n"
                        + "Doctor: " + doctorName + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Visit Type: " + visitType + "\n\n"
                        + "Previous Schedule:\n"
                        + "Date: " + oldAppointmentDate.format(dateFormatter) + "\n"
                        + "Time: " + oldStartTime.format(timeFormatter)
                        + " - " + oldEndTime.format(timeFormatter) + "\n\n"
                        + "New Schedule:\n"
                        + "Date: " + newAppointmentDate.format(dateFormatter) + "\n"
                        + "Time: " + newStartTime.format(timeFormatter)
                        + " - " + newEndTime.format(timeFormatter) + "\n\n"
                        + "Please take note of your updated appointment schedule.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    private String buildUrl(String path, String rawToken) {

        String normalizedBaseUrl = baseUrl.trim();

        if (normalizedBaseUrl.isBlank()
                || (!normalizedBaseUrl.startsWith("https://")
                && !normalizedBaseUrl.startsWith("http://"))) {
            throw new IllegalStateException(
                    "Clinic application base URL is invalid."
            );
        }

        while (normalizedBaseUrl.endsWith("/")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(
                    0,
                    normalizedBaseUrl.length() - 1
            );
        }

        String encodedToken = URLEncoder.encode(
                rawToken,
                StandardCharsets.UTF_8
        );

        return normalizedBaseUrl
                + path
                + "?token="
                + encodedToken;
    }

    private void validateEmailDetails(
            String recipientEmail,
            String rawToken,
            LocalDateTime expiresAt
    ) {
        if (recipientEmail == null || recipientEmail.isBlank()
                || rawToken == null || rawToken.isBlank()
                || expiresAt == null) {

            throw new IllegalArgumentException(
                    "Recipient email, token and expiry are required."
            );
        }
    }

    public void sendAppointmentReminderEmail(
            String recipientEmail,
            String patientName,
            String doctorName,
            String branchName,
            LocalDate appointmentDate,
            LocalTime startTime,
            LocalTime endTime,
            String visitType
    ) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Upcoming Appointment Reminder");

        message.setText(
                "Hello " + patientName + ",\n\n"
                        + "This is a reminder of your upcoming clinic appointment.\n\n"
                        + "Appointment Details:\n"
                        + "Doctor: " + doctorName + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Date: " + appointmentDate.format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy")
                ) + "\n"
                        + "Time: " + startTime + " - " + endTime + "\n"
                        + "Visit Type: " + visitType + "\n\n"
                        + "Please arrive on time for your appointment.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendMedicalRecordFinalizedEmail(
            String recipientEmail,
            String patientName,
            String doctorName,
            String branchName,
            LocalDateTime finalizedAt,
            int versionNumber
    ) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Your Medical Record Has Been Finalized");

        String formattedDate = finalizedAt.format(
                DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")
        );

        message.setText(
                "Dear " + patientName + ",\n\n"
                        + "Your medical record has been finalized successfully.\n\n"
                        + "Doctor: " + doctorName + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Finalized At: " + formattedDate + "\n"
                        + "Record Version: " + versionNumber + "\n\n"
                        + "You can log in to your patient account to view "
                        + "your complete medical record.\n\n"
                        + "Patient Portal: " + baseUrl + "/patient/medical-records\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendPrescriptionCreatedEmail(
            String recipientEmail,
            String patientName,
            String doctorName,
            String branchName,
            LocalDateTime prescriptionDate,
            int versionNumber
    ) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Your Prescription Has Been Created");

        String formattedDate = prescriptionDate.format(
                DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")
        );

        message.setText(
                "Dear " + patientName + ",\n\n"
                        + "A new prescription has been created for you.\n\n"
                        + "Doctor: " + doctorName + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Prescription Date: " + formattedDate + "\n"
                        + "Prescription Version: " + versionNumber + "\n\n"
                        + "You can log in to your patient account to view "
                        + "your prescription details.\n\n"
                        + "Patient Portal: " + baseUrl + "/patient/prescriptions\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }

    public void sendPaymentSuccessfulEmail(
            String recipientEmail,
            String patientName,
            String billNumber,
            String branchName,
            String paymentMethod,
            BigDecimal amount,
            String paymentReference,
            String receiptNumber,
            LocalDateTime paidAt
    ) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Payment Successful - Clinic Management System");

        message.setText(
                "Hello " + patientName + ",\n\n"
                        + "Your payment has been successfully processed.\n\n"
                        + "Payment Details:\n"
                        + "Bill Number: " + billNumber + "\n"
                        + "Branch: " + branchName + "\n"
                        + "Payment Method: " + paymentMethod + "\n"
                        + "Amount Paid: RM " + amount.toPlainString() + "\n"
                        + "Payment Reference: " + paymentReference + "\n"
                        + "Receipt Number: " + receiptNumber + "\n"
                        + "Payment Date: " + paidAt.format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")
                ) + "\n\n"
                        + "Thank you for your payment.\n\n"
                        + "Regards,\n"
                        + "Clinic Management System"
        );

        mailSender.send(message);
    }
}
