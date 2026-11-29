package view.admin;

import model.DashboardSummary;
import model.MovieSales;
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
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;

/** Tổng quan: số liệu chính và phim bán chạy 30 ngày gần đây. */
public class DashboardPanel extends JPanel implements Reloadable {

    private final ReportService reportService = new ReportService();
    private final JPanel metrics = new JPanel(new GridLayout(0, 4, 12, 12));
    private final DefaultTableModel topModel = new DefaultTableModel(
            new Object[]{"Phim", "Số vé", "Doanh thu"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable topTable = new JTable(topModel);

    public DashboardPanel() {
        super(new BorderLayout(0, AppTheme.PAD * 2));
        setBackground(AppTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2, AppTheme.PAD * 2));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Tổng quan");
        title.setFont(AppTheme.FONT_TITLE);
        StyledButton btnRefresh = new StyledButton("Làm mới", StyledButton.Kind.SECONDARY);
        btnRefresh.addActionListener(e -> reload());
        header.add(title, BorderLayout.WEST);
        header.add(btnRefresh, BorderLayout.EAST);

        metrics.setOpaque(false);

        JPanel section = new JPanel(new BorderLayout(0, AppTheme.PAD));
        section.setOpaque(false);
        JLabel topTitle = new JLabel("Phim bán chạy 30 ngày gần đây");
        topTitle.setFont(AppTheme.FONT_SUBTITLE);
        topTable.setRowHeight(26);
        topTable.getTableHeader().setFont(AppTheme.FONT_BODY.deriveFont(Font.BOLD));
        section.add(topTitle, BorderLayout.NORTH);
        section.add(new JScrollPane(topTable), BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(0, AppTheme.PAD * 2));
        body.setOpaque(false);
        body.add(metrics, BorderLayout.NORTH);
        body.add(section, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        reload();
    }

    @Override
    public void reload() {
        try {
            DashboardSummary s = reportService.getDashboard();
            metrics.removeAll();
            metrics.add(metricCard("Tổng số phim", String.valueOf(s.getTotalMovies())));
            metrics.add(metricCard("Tổng số khách hàng", String.valueOf(s.getTotalCustomers())));
            metrics.add(metricCard("Tổng số vé đã bán", String.valueOf(s.getTotalTickets())));
            metrics.add(metricCard("Tổng doanh thu", Formatter.money(s.getTotalRevenue())));
            metrics.add(metricCard("Vé bán hôm nay", String.valueOf(s.getTodayTickets())));
            metrics.add(metricCard("Doanh thu hôm nay", Formatter.money(s.getTodayRevenue())));
            metrics.add(metricCard("Doanh thu tháng này", Formatter.money(s.getMonthRevenue())));
            metrics.add(metricCard("Suất chiếu sắp tới", String.valueOf(s.getUpcomingShowtimes())));
            metrics.revalidate();
            metrics.repaint();

            LocalDate today = LocalDate.now();
            List<MovieSales> top = reportService.getTopMovies(today.minusDays(30), today);
            topModel.setRowCount(0);
            for (MovieSales m : top) {
                topModel.addRow(new Object[]{m.getTitle(), m.getTickets(), Formatter.money(m.getRevenue())});
            }
        } catch (AppException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JPanel metricCard(String label, String value) {
        JPanel card = AppTheme.card();
        card.setLayout(new GridLayout(2, 1, 0, 6));
        JLabel lbl = new JLabel(label);
        lbl.setFont(AppTheme.FONT_SMALL);
        lbl.setForeground(AppTheme.TEXT_MUTED);
        JLabel val = new JLabel(value);
        val.setFont(AppTheme.FONT_TITLE.deriveFont(20f));
        val.setForeground(AppTheme.TEXT);
        card.add(lbl);
        card.add(val);
        return card;
    }
}
