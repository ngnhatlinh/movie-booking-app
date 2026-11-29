package util;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Định dạng tiền, ngày và giờ theo kiểu Việt Nam. */
public final class Formatter {

    private static final NumberFormat MONEY = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private Formatter() {}

    public static String money(double amount) {
        return MONEY.format(Math.round(amount)) + " đ";
    }

    public static String date(LocalDate value) {
        return DATE.format(value);
    }

    public static String time(LocalDateTime value) {
        return TIME.format(value);
    }

    public static String dateTime(LocalDateTime value) {
        return DATE_TIME.format(value);
    }
}
