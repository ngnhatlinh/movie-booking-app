package view.theme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/** Bảng màu, font và khoảng cách dùng chung cho toàn bộ giao diện. Đổi giao diện chỉ cần sửa ở đây. */
public final class AppTheme {

    public static final Color RED = new Color(0xC8102E);
    public static final Color RED_HOVER = new Color(0xA30D25);
    public static final Color INK = new Color(0x161616);
    public static final Color BG = new Color(0xF3F3F4);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x1F1F1F);
    public static final Color TEXT_MUTED = new Color(0x6B6B6B);
    public static final Color BORDER = new Color(0xD9D9DC);

    public static final Color SEAT_FREE = Color.WHITE;
    public static final Color SEAT_CHOSEN = RED;
    public static final Color SEAT_BOOKED = new Color(0xB8B8BC);
    public static final Color SEAT_INACTIVE = new Color(0xEFEFF1);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);

    public static final int RADIUS = 12;
    public static final int PAD = 12;

    private AppTheme() {}

    /** Gọi một lần trong Main, trước khi mở cửa sổ đầu tiên. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Không đặt được giao diện hệ thống thì dùng giao diện mặc định
        }
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("TextArea.font", FONT_BODY);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY);
    }

    /** Khung trắng có khoảng đệm, dùng làm thẻ nội dung. */
    public static JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(PAD * 2, PAD * 2, PAD * 2, PAD * 2));
        return panel;
    }
}
