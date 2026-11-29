package view.customer;

import model.Seat;
import model.Showtime;
import model.Ticket;
import model.User;
import service.BookingService;
import util.AppException;
import util.Formatter;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dialog.ModalityType;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;
import java.util.stream.Collectors;

/** Chọn ghế cho một suất chiếu, xem tổng tiền, giữ ghế rồi chuyển sang thanh toán. */
public class SeatSelectionDialog extends JDialog {

    private final User user;
    private final Showtime showtime;
    private final BookingService bookingService = new BookingService();
    private final JPanel mapHolder = new JPanel(new BorderLayout());
    private final JLabel lblSummary = new JLabel("Chưa chọn ghế nào.");
    private final StyledButton btnConfirm = new StyledButton("Giữ ghế và thanh toán", StyledButton.Kind.PRIMARY);
    private SeatMapPanel seatMap;

    public SeatSelectionDialog(Window owner, User user, Showtime showtime) {
        super(owner, "Chọn ghế", ModalityType.APPLICATION_MODAL);
        this.user = user;
        this.showtime = showtime;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildHeader(), BorderLayout.NORTH);
        add(mapHolder, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        btnConfirm.addActionListener(e -> confirm());
        btnConfirm.setEnabled(false);
        reloadSeats();

        setSize(760, 620);
        setLocationRelativeTo(owner);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.CARD);
        header.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, 0, AppTheme.PAD * 2));

        JLabel title = new JLabel(showtime.getMovieTitle());
        title.setFont(AppTheme.FONT_SUBTITLE);
        JLabel detail = new JLabel("Phòng " + showtime.getRoomName() + "   •   " + Formatter.dateTime(showtime.getStartTime()));
        detail.setFont(AppTheme.FONT_SMALL);
        detail.setForeground(AppTheme.TEXT_MUTED);

        header.add(title, BorderLayout.NORTH);
        header.add(detail, BorderLayout.SOUTH);
        return header;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(AppTheme.CARD);
        footer.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));

        lblSummary.setFont(AppTheme.FONT_BODY);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(AppTheme.CARD);
        buttons.add(btnConfirm);

        footer.add(lblSummary, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        return footer;
    }

    private void reloadSeats() {
        try {
            List<Seat> seats = bookingService.getSeatMap(showtime.getShowtimeId());
            mapHolder.removeAll();
            seatMap = new SeatMapPanel(seats, this::updateSummary);
            mapHolder.add(seatMap, BorderLayout.CENTER);
            mapHolder.revalidate();
            mapHolder.repaint();
            updateSummary();
        } catch (AppException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateSummary() {
        List<Seat> selected = seatMap == null ? List.of() : seatMap.getSelectedSeats();
        btnConfirm.setEnabled(!selected.isEmpty());
        if (selected.isEmpty()) {
            lblSummary.setText("Chưa chọn ghế nào.");
            return;
        }
        String names = selected.stream().map(Seat::getSeatNumber).collect(Collectors.joining(", "));
        double total = 0;
        for (Seat seat : selected) {
            total += showtime.getBasePrice() + seat.getSurcharge();
        }
        lblSummary.setText("Đã chọn: " + names + "   •   Tổng tiền: " + Formatter.money(total));
    }

    private void confirm() {
        if (seatMap == null) return;
        List<Integer> seatIds = seatMap.getSelectedSeats().stream()
                .map(Seat::getSeatId)
                .collect(Collectors.toList());
        if (seatIds.isEmpty()) return;
        try {
            Ticket ticket = bookingService.holdSeats(user.getUserId(), showtime.getShowtimeId(), seatIds);
            new CheckoutDialog(this, ticket, () -> { }).setVisible(true);
            dispose();
        } catch (AppException ex) {
            showError(ex.getMessage());
            reloadSeats();
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Chưa thể đặt vé", JOptionPane.WARNING_MESSAGE);
    }
}
