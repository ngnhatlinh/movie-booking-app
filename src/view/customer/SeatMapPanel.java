package view.customer;

import model.Seat;
import view.theme.AppTheme;
import view.theme.SeatButton;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.util.Comparator;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Sơ đồ ghế của một suất chiếu. Dữ liệu ghế do service cung cấp, không viết cứng trong view. */
public class SeatMapPanel extends JPanel {

    private final List<SeatButton> seatButtons = new ArrayList<>();
    private final Runnable onSelectionChanged;

    public SeatMapPanel(List<Seat> seats, Runnable onSelectionChanged) {
        this.onSelectionChanged = onSelectionChanged;
        setLayout(new BorderLayout(0, AppTheme.PAD));
        setBackground(AppTheme.CARD);
        add(buildScreen(), BorderLayout.NORTH);
        add(buildRows(seats), BorderLayout.CENTER);
        add(buildLegend(), BorderLayout.SOUTH);
    }

    /** Danh sách ghế người dùng đang chọn. */
    public List<Seat> getSelectedSeats() {
        List<Seat> selected = new ArrayList<>();
        for (SeatButton button : seatButtons) {
            if (button.isChosen()) {
                selected.add(button.getSeat());
            }
        }
        return selected;
    }

    private JLabel buildScreen() {
        JLabel screen = new JLabel("Màn hình", JLabel.CENTER);
        screen.setOpaque(true);
        screen.setBackground(AppTheme.BG);
        screen.setForeground(AppTheme.TEXT_MUTED);
        screen.setFont(AppTheme.FONT_SMALL);
        screen.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        return screen;
    }

    private JPanel buildRows(List<Seat> seats) {
        Map<String, List<Seat>> rows = new TreeMap<>();
        for (Seat seat : seats) {
            rows.computeIfAbsent(rowLetters(seat.getSeatNumber()), k -> new ArrayList<>()).add(seat);
        }

        JPanel grid = new JPanel();
        grid.setLayout(new BoxLayout(grid, BoxLayout.Y_AXIS));
        grid.setBackground(AppTheme.CARD);

        for (Map.Entry<String, List<Seat>> entry : rows.entrySet()) {
            List<Seat> rowSeats = entry.getValue();
            rowSeats.sort(Comparator.comparingInt((Seat s) -> seatNumberOf(s.getSeatNumber())));

            JPanel line = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
            line.setBackground(AppTheme.CARD);

            JLabel rowLabel = new JLabel(entry.getKey());
            rowLabel.setFont(AppTheme.FONT_SMALL.deriveFont(Font.BOLD));
            rowLabel.setPreferredSize(new Dimension(24, 34));
            line.add(rowLabel);

            for (Seat seat : rowSeats) {
                SeatButton button = new SeatButton(seat);
                button.addActionListener(e -> toggle(button));
                seatButtons.add(button);
                line.add(button);
            }
            grid.add(line);
        }
        return grid;
    }

    private JPanel buildLegend() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        legend.setBackground(AppTheme.CARD);
        legend.add(legendItem("Trống", AppTheme.TEXT_MUTED));
        legend.add(legendItem("Đang chọn", AppTheme.SEAT_CHOSEN));
        legend.add(legendItem("Đã đặt", AppTheme.SEAT_BOOKED));
        legend.add(legendItem("VIP", AppTheme.RED));
        legend.add(legendItem("Ngừng hoạt động", AppTheme.SEAT_INACTIVE));
        return legend;
    }

    private static JLabel legendItem(String text, Color color) {
        String hex = String.format("#%06X", color.getRGB() & 0xFFFFFF);
        JLabel label = new JLabel("<html><font color='" + hex + "'>■</font> " + text + "</html>");
        label.setFont(AppTheme.FONT_SMALL);
        label.setForeground(AppTheme.TEXT_MUTED);
        return label;
    }

    private void toggle(SeatButton button) {
        if (!button.isFreeSeat()) {
            return;
        }
        button.setChosen(!button.isChosen());
        onSelectionChanged.run();
    }

    /** "A10" -> "A" */
    private static String rowLetters(String seatNumber) {
        return seatNumber.replaceAll("\\d", "");
    }

    /** "A10" -> 10, dùng để sắp xếp ghế trong một hàng đúng thứ tự số. */
    private static int seatNumberOf(String seatNumber) {
        String digits = seatNumber.replaceAll("\\D", "");
        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }
}
