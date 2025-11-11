package _a._a.demo.util;
import  java.util.regex.Pattern;
import jakarta.validation.constraints.*;

public final class CsvValidators {

    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9\\-]{7,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    private CsvValidators() {}

    public static boolean isValidEmail(String email) {
        if (email == null) return false;
        return EMAIL.matcher(email).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        return PHONE.matcher(phone).matches();
    }

    public static boolean isNonEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }
}