package com.petvitaliz.util;

public final class Cpf {

    private Cpf() {
    }

    public static String digits(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    public static boolean isValid(String cpf) {
        String digits = digits(cpf);
        if (digits.length() != 11 || digits.chars().distinct().count() == 1) {
            return false;
        }
        return checkDigit(digits, 9) == digits.charAt(9) - '0'
                && checkDigit(digits, 10) == digits.charAt(10) - '0';
    }

    public static String withCheckDigits(String base) {
        String digits = digits(base);
        digits += checkDigit(digits, 9);
        return digits + checkDigit(digits, 10);
    }

    public static String formatted(String cpf) {
        String digits = digits(cpf);
        if (digits.length() != 11) {
            return digits;
        }
        return digits.substring(0, 3) + "." + digits.substring(3, 6) + "."
                + digits.substring(6, 9) + "-" + digits.substring(9);
    }

    private static int checkDigit(String digits, int length) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += (digits.charAt(i) - '0') * (length + 1 - i);
        }
        int rest = (sum * 10) % 11;
        return rest == 10 ? 0 : rest;
    }
}
