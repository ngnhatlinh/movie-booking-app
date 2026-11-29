package view.customer;

import model.Ticket;
import service.BookingService;
import util.AppException;
import util.Formatter;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dialog.ModalityType;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.Duration;
import java.time.LocalDateTime;

/** Thanh toán giả lập cho vé đang giữ ghế, có đếm ngược thời gian giữ ghế. */
public class CheckoutDialog extends JDialog {

    private static final String[] METHOD_LABELS = {"Tiền mặt tại quầy", "Thẻ ngân hàng", "Ví điện tử"};
    private static final String[] METHOD_CODES = {"CASH", "CARD", "EWALLET"};

    private final BookingService bookingService = new BookingService();
    private final Ticket ticket;
    private final Runnable onFinished;
    private final JComboBox<String> cbMethod = new JComboBox<>(METHOD_LABELS);
    private final JLabel lblCountdown = new JLabel(" ");
    private final StyledButton btnPay = new StyledButton("Thanh toán", StyledButton.Kind.PRIMARY);
    private final javax.swing.Timer timer;

    public CheckoutDialog(Window owner, Ticket ticket, Runnable onFinished) {
        super(owner, "Thanh toán", ModalityType.APPLICATION_MODAL);
        this.ticket = ticket;
        this.onFinished = onFinished;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildSummary(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        btnPay.addActionListener(e -> pay());
        timer = new javax.swing.Timer(1000, e -> updateCountdown());
        timer.start();
        updateCountdown();

        setSize(480, 440);
        setLocationRelativeTo(owner);
    }

    private JPanel buildSummary() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 6, 6));
        panel.setBackground(AppTheme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD, AppTheme.PAD * 2));

        JLabel title = new JLabel(ticket.getMovieTitle());
        title.setFont(AppTheme.FONT_SUBTITLE);
        panel.add(title);
        panel.add(new JLabel("Mã vé: " + ticket.getTicketCode()));
        panel.add(new JLabel("Phòng: " + ticket.getRoomName() + "   •   " + Formatter.dateTime(ticket.getStartTime())));
        panel.add(new JLabel("Ghế: " + ticket.getSeatNumbers()));
        JLabel total = new JLabel("Tổng tiền: " + Formatter.money(ticket.getTotalAmount()));
        total.setFont(AppTheme.FONT_SUBTITLE);
        panel.add(total);

        lblCountdown.setFont(AppTheme.FONT_SMALL);
        lblCountdown.setForeground(AppTheme.RED);
        panel.add(lblCountdown);

        JPanel methodRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        methodRow.setBackground(AppTheme.CARD);
        methodRow.add(new JLabel("Hình thức thanh toán:"));
        methodRow.add(cbMethod);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(AppTheme.CARD);
        wrapper.add(panel, BorderLayout.CENTER);
        wrapper.add(methodRow, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel buildFooter() {
        StyledButton btnClose = new StyledButton("Đóng", StyledButton.Kind.SECONDARY);
        btnClose.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setBackground(AppTheme.CARD);
        footer.setBorder(BorderFactory.createEmptyBorder(0, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));
        footer.add(btnClose);
        footer.add(btnPay);
        return footer;
    }

    private void updateCountdown() {
        LocalDateTime expires = ticket.getExpiresAt();
        if (expires == null) {
            lblCountdown.setText(" ");
            return;
        }
        long seconds = Duration.between(LocalDateTime.now(), expires).getSeconds();
        if (seconds <= 0) {
            lblCountdown.setText("Đã hết thời gian giữ ghế. Vui lòng đặt lại.");
            btnPay.setEnabled(false);
            timer.stop();
            return;
        }
        lblCountdown.setText(String.format("Thời gian giữ ghế còn lại: %02d:%02d", seconds / 60, seconds % 60));
    }

    private void pay() {
        try {
            bookingService.payTicket(ticket.getTicketId(), METHOD_CODES[cbMethod.getSelectedIndex()]);
            JOptionPane.showMessageDialog(this, "Thanh toán thành công. Vé của bạn đã được xác nhận.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Chưa thể thanh toán", JOptionPane.WARNING_MESSAGE);
            updateCountdown();
        }
    }

    @Override
    public void dispose() {
        if (timer.isRunning()) timer.stop();
        super.dispose();
        if (onFinished != null) onFinished.run();
    }
}
