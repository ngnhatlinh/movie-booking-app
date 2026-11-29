package view.admin;

import model.MovieSales;
import model.RevenueRow;
import service.ReportService;
import util.AppException;
import util.Formatter;
import view.theme.AppTheme;
import view.theme.StyledButton;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Báo cáo doanh thu theo ngày và phim bán chạy trong một khoảng thời gian. */
public class ReportsPanel extends JPanel implements Reloadable {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ReportService reportService = new ReportService();
    private final JTextField txtFrom = new JTextField(10);
    private final JTextField txtTo = new JTextField(10);
    private final JLabel lblTotals = new JLabel(" ");
    private final DefaultTableModel dayModel = readOnly("Ngày", "Số vé", "Doanh thu");
    private final DefaultTableModel movieModel = readOnly("Phim", "Số vé", "Doanh thu");

    public ReportsPanel() {
        super(new BorderLayout(0, AppTheme.PAD * 2));
        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));

        txtFrom.setText(LocalDate.now().minusDays(6).format(DATE));
        txtTo.setText(LocalDate.now().format(DATE));

        StyledButton btnView = new StyledButton("Xem báo cáo", StyledButton.Kind.PRIMARY);
        btnView.addActionListener(e -> reload());

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Từ ngày"));
        filters.add(txtFrom);
        filters.add(new JLabel("đến"));
        filters.add(txtTo);
        filters.add(btnView);

        lblTotals.setFont(AppTheme.FONT_SUBTITLE);
        lblTotals.setForeground(AppTheme.TEXT);

        JPanel top = new JPanel(new BorderLayout(0, AppTheme.PAD));
        top.setOpaque(false);
        top.add(filters, BorderLayout.NORTH);
        top.add(lblTotals, BorderLayout.SOUTH);

        JPanel tables = new JPanel(new GridLayout(1, 2, AppTheme.PAD * 2, 0));
        tables.setOpaque(false);
        tables.add(section("Doanh thu theo ngày", dayModel));
        tables.add(section("Phim bán chạy", movieModel));

        add(top, BorderLayout.NORTH);
        add(tables, BorderLayout.CENTER);
        reload();
    }

    private static DefaultTableModel readOnly(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JPanel section(String title, DefaultTableModel model) {
        JPanel panel = new JPanel(new BorderLayout(0, AppTheme.PAD));
        panel.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(AppTheme.FONT_SUBTITLE);
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));
        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void reload() {
        LocalDate from;
        LocalDate to;
        try {
            from = LocalDate.parse(txtFrom.getText().trim(), DATE);
            to = LocalDate.parse(txtTo.getText().trim(), DATE);
        } catch (DateTimeParseException ex) {
            warn("Ngày không đúng định dạng dd/MM/yyyy.");
            return;
        }
        if (to.isBefore(from)) {
            warn("Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
            return;
        }
        try {
            List<RevenueRow> days = reportService.getRevenueByDay(from, to);
            List<MovieSales> movies = reportService.getTopMovies(from, to);

            dayModel.setRowCount(0);
            int totalTickets = 0;
            double totalRevenue = 0;
            for (RevenueRow r : days) {
                dayModel.addRow(new Object[]{r.getLabel(), r.getTickets(), Formatter.money(r.getRevenue())});
                totalTickets += r.getTickets();
                totalRevenue += r.getRevenue();
            }

            movieModel.setRowCount(0);
            for (MovieSales m : movies) {
                movieModel.addRow(new Object[]{m.getTitle(), m.getTickets(), Formatter.money(m.getRevenue())});
            }

            lblTotals.setText("Tổng: " + totalTickets + " vé, doanh thu " + Formatter.money(totalRevenue));
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Chú ý", JOptionPane.WARNING_MESSAGE);
    }
}
