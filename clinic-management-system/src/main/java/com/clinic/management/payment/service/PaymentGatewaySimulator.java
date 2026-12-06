
package com.clinic.management.payment.service;

import com.clinic.management.payment.dto.CreatePaymentRequest;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class PaymentGatewaySimulator {

    public PaymentResult processPayment(CreatePaymentRequest request) {

        if (request == null || request.getPaymentMethod() == null) {
            return failed("Please select a payment method.");
        }

        switch (request.getPaymentMethod()) {

            case CARD:
                return processCardPayment(request);

            case ONLINE_TRANSFER:
                return processOnlineTransfer(request);

            case E_WALLET:
                return processEWalletPayment(request);

            default:
                return failed(
                        "This payment method is not available online."
                );
        }
    }

    private PaymentResult processCardPayment(CreatePaymentRequest request) {

        if (isBlank(request.getCardholderName())) {
            return failed("Please enter the cardholder name.");
        }

        String cardNumber = request.getCardNumber() == null
                ? ""
                : request.getCardNumber().replaceAll("\\s+", "");

        if (!cardNumber.matches("\\d{13,19}")
                || !passesLuhnCheck(cardNumber)) {
            return failed("Please enter a valid card number.");
        }

        if (!isValidExpiry(
                request.getExpiryMonth(),
                request.getExpiryYear())) {
            return failed("The card expiry date is invalid or expired.");
        }

        if (request.getCvv() == null
                || !request.getCvv().matches("\\d{3,4}")) {
            return failed("Please enter a valid CVV.");
        }

        return success("Card payment accepted.");
    }

    private PaymentResult processOnlineTransfer(CreatePaymentRequest request) {

        if (isBlank(request.getBankName())) {
            return failed("Please select a bank.");
        }

        return success("Online transfer accepted.");
    }

    private PaymentResult processEWalletPayment(CreatePaymentRequest request) {

        if (isBlank(request.getEWalletProvider())) {
            return failed("Please select an e-wallet provider.");
        }

        String phone = request.getPhoneNumber() == null
                ? ""
                : request.getPhoneNumber().replaceAll("[\\s-]", "");

        if (!phone.matches("\\+?\\d{8,15}")) {
            return failed("Please enter a valid phone number.");
        }

        return success("E-wallet payment accepted.");
    }

    private boolean isValidExpiry(String month, String year) {

        try {
            int expiryMonth = Integer.parseInt(month);
            int expiryYear = Integer.parseInt(year);

            if (expiryMonth < 1 || expiryMonth > 12
                    || year.length() != 4) {
                return false;
            }

            YearMonth expiryDate =
                    YearMonth.of(expiryYear, expiryMonth);

            return !expiryDate.isBefore(YearMonth.now());

        } catch (RuntimeException exception) {
            return false;
        }
    }

    private boolean passesLuhnCheck(String cardNumber) {

        int sum = 0;
        boolean doubleDigit = false;

        for (int i = cardNumber.length() - 1; i >= 0; i--) {

            int digit = Character.getNumericValue(
                    cardNumber.charAt(i));

            if (doubleDigit) {
                digit *= 2;

                if (digit > 9) {
                    digit -= 9;
                }
            }

            sum += digit;
            doubleDigit = !doubleDigit;
        }

        return sum % 10 == 0;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private PaymentResult success(String message) {
        return new PaymentResult(PaymentStatus.SUCCESS, message);
    }

    private PaymentResult failed(String message) {
        return new PaymentResult(PaymentStatus.FAILED, message);
    }

    public record PaymentResult(
            PaymentStatus status,
            String message
    ) {
    }
}
