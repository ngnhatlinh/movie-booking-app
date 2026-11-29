package view.theme;

import model.Seat;
import util.Formatter;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Một ô ghế trên sơ đồ. Màu thể hiện trạng thái:
 * trống (trắng), đang chọn (đỏ), đã đặt (xám), ngừng hoạt động (xám nhạt). Ghế VIP có viền đỏ.
 */
public class SeatButton extends JButton {

    public static final String FREE = "FREE";
    public static final String BOOKED = "BOOKED";
    public static final String INACTIVE = "INACTIVE";

    private final Seat seat;
    private boolean chosen;

    public SeatButton(Seat seat) {
        super(seat.getSeatNumber());
        this.seat = seat;
        setPreferredSize(new Dimension(54, 34));
        setFont(AppTheme.FONT_SMALL.deriveFont(Font.BOLD));
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setEnabled(FREE.equals(seat.getStatus()));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(buildTooltip());
    }

    public Seat getSeat() {
        return seat;
    }

    public boolean isChosen() {
        return chosen;
    }

    public void setChosen(boolean chosen) {
        this.chosen = chosen;
        repaint();
    }

    public boolean isFreeSeat() {
        return FREE.equals(seat.getStatus());
    }

    private String buildTooltip() {
        if (BOOKED.equals(seat.getStatus())) {
            return "Ghế đã có người đặt";
        }
        if (INACTIVE.equals(seat.getStatus())) {
            return "Ghế đang ngừng hoạt động";
        }
        String type = "VIP".equals(seat.getSeatType()) ? "Ghế VIP" : "Ghế thường";
        if (seat.getSurcharge() > 0) {
            return type + " (phụ thu " + Formatter.money(seat.getSurcharge()) + ")";
        }
        return type;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill = AppTheme.SEAT_FREE;
        Color text = AppTheme.TEXT;
        Color border = AppTheme.BORDER;

        if (INACTIVE.equals(seat.getStatus())) {
            fill = AppTheme.SEAT_INACTIVE;
            text = AppTheme.TEXT_MUTED;
        } else if (BOOKED.equals(seat.getStatus())) {
            fill = AppTheme.SEAT_BOOKED;
            text = Color.WHITE;
        } else if (chosen) {
            fill = AppTheme.SEAT_CHOSEN;
            text = Color.WHITE;
            border = AppTheme.SEAT_CHOSEN;
        } else if ("VIP".equals(seat.getSeatType())) {
            border = AppTheme.RED;
        }

        int w = getWidth() - 1;
        int h = getHeight() - 1;
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w, h, 10, 10);
        g2.setColor(border);
        g2.drawRoundRect(0, 0, w, h, 10, 10);
        g2.dispose();

        setForeground(text);
        super.paintComponent(g);
    }
}
