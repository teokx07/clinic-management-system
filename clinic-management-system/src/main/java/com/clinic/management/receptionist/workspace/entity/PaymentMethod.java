package com.clinic.management.receptionist.workspace.entity;

import java.util.Arrays;
import java.util.List;

public enum PaymentMethod {
    //            label             simulated  counter  online
    CASH("Cash",            false,     true,    false),
    CARD("Card",            true,      true,    true),
    ONLINE_TRANSFER("Online transfer", true, false, true),
    E_WALLET("E-wallet",    true,      false,   true);

    private final String label;
    private final boolean simulated;
    private final boolean counter;
    private final boolean online;

    PaymentMethod(String label, boolean simulated, boolean counter, boolean online) {
        this.label = label;
        this.simulated = simulated;
        this.counter = counter;
        this.online = online;
    }

    public String getLabel() { return label; }

    /** Non-cash methods are simulated (no external payment gateway). */
    public boolean isSimulated() { return simulated; }

    /** Can the receptionist record this method at the clinic counter? */
    public boolean isCounter() { return counter; }

    /** Can the patient pay with this method through the system (simulated online payment)? */
    public boolean isOnline() { return online; }

    public static List<PaymentMethod> counterMethods() {
        return Arrays.stream(values()).filter(PaymentMethod::isCounter).toList();
    }

    public static List<PaymentMethod> onlineMethods() {
        return Arrays.stream(values()).filter(PaymentMethod::isOnline).toList();
    }
}
