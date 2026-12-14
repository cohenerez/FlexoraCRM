package com.flexora.backend.integration.sms;


public final class IsraeliPhone {

    private IsraeliPhone() {
    }

    public static String normalize(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.trim().replaceAll("\\D", "");
        if (digits.startsWith("00972")) {
            digits = digits.substring(2);
        }
        if (digits.startsWith("972")) {
            String national = digits.substring(3);
            if (national.length() != 9) {
                return null;
            }
            return "0" + national;
        }
        if (digits.startsWith("0")) {
            return digits.length() == 10 ? digits : null;
        }
        if (digits.length() == 9 && digits.startsWith("5")) {
            return "0" + digits;
        }
        return null;
    }

    public static boolean isSendable(String phone) {
        return normalize(phone) != null;
    }
}
