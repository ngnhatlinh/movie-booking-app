package dao;

import db.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import model.DashboardSummary;
import model.MovieSales;
import model.RevenueRow;

/** SQL-backed dashboard and sales reports. */
public class ReportDAO {
    public DashboardSummary getDashboard(LocalDate today) {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM dbo.Movies WHERE IsActive=1) AS TotalMovies,"
                + "(SELECT COUNT(*) FROM dbo.Users WHERE IsActive=1 AND Role='CUSTOMER') AS TotalCustomers,"
                + "(SELECT COUNT(*) FROM dbo.Tickets WHERE Status='CONFIRMED') AS TotalTickets,"
                + "(SELECT COALESCE(SUM(TotalAmount),0) FROM dbo.Tickets WHERE Status='CONFIRMED') AS TotalRevenue,"
                + "(SELECT COUNT(*) FROM dbo.Tickets WHERE Status='CONFIRMED' AND ConfirmedAt>=? AND ConfirmedAt<?) AS TodayTickets,"
                + "(SELECT COALESCE(SUM(TotalAmount),0) FROM dbo.Tickets WHERE Status='CONFIRMED' AND ConfirmedAt>=? AND ConfirmedAt<?) AS TodayRevenue,"
                + "(SELECT COALESCE(SUM(TotalAmount),0) FROM dbo.Tickets WHERE Status='CONFIRMED' AND ConfirmedAt>=? AND ConfirmedAt<?) AS MonthRevenue,"
                + "(SELECT COUNT(*) FROM dbo.Showtimes WHERE IsActive=1 AND StartTime>GETDATE()) AS UpcomingShowtimes";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setTimestamp(1, java.sql.Timestamp.valueOf(today.atStartOfDay()));
            p.setTimestamp(2, java.sql.Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
            p.setTimestamp(3, java.sql.Timestamp.valueOf(today.atStartOfDay()));
            p.setTimestamp(4, java.sql.Timestamp.valueOf(today.plusDays(1).atStartOfDay()));
            java.time.YearMonth month = java.time.YearMonth.from(today);
            p.setTimestamp(5, java.sql.Timestamp.valueOf(month.atDay(1).atStartOfDay()));
            p.setTimestamp(6, java.sql.Timestamp.valueOf(month.plusMonths(1).atDay(1).atStartOfDay()));
            try (ResultSet rs = p.executeQuery()) {
                rs.next();
                return new DashboardSummary(rs.getInt("TotalMovies"), rs.getInt("TotalCustomers"), rs.getInt("TotalTickets"),
                        rs.getBigDecimal("TotalRevenue").doubleValue(), rs.getInt("TodayTickets"), rs.getBigDecimal("TodayRevenue").doubleValue(),
                        rs.getBigDecimal("MonthRevenue").doubleValue(), rs.getInt("UpcomingShowtimes"));
            }
        } catch (SQLException ex) { throw new DatabaseException("tạo thống kê tổng quan", ex); }
    }

    public List<RevenueRow> getRevenueByDay(LocalDate from, LocalDate to) {
        String sql = "SELECT CONVERT(VARCHAR(10),CAST(ConfirmedAt AS DATE),23) AS Label,COUNT(*) AS Tickets,"
                + "SUM(TotalAmount) AS Revenue FROM dbo.Tickets WHERE Status='CONFIRMED' AND ConfirmedAt>=? AND ConfirmedAt<? "
                + "GROUP BY CAST(ConfirmedAt AS DATE) ORDER BY CAST(ConfirmedAt AS DATE)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setTimestamp(1, java.sql.Timestamp.valueOf(from.atStartOfDay()));
            p.setTimestamp(2, java.sql.Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = p.executeQuery()) {
                List<RevenueRow> rows = new ArrayList<>();
                while (rs.next()) rows.add(new RevenueRow(rs.getString("Label"), rs.getInt("Tickets"), rs.getBigDecimal("Revenue").doubleValue()));
                return rows;
            }
        } catch (SQLException ex) { throw new DatabaseException("tổng hợp doanh thu theo ngày", ex); }
    }

    public List<MovieSales> getTopMovies(LocalDate from, LocalDate to) {
        String sql = "SELECT m.Title,COUNT(*) AS Tickets,SUM(t.TotalAmount) AS Revenue FROM dbo.Tickets t "
                + "JOIN dbo.Showtimes s ON s.ShowtimeID=t.ShowtimeID JOIN dbo.Movies m ON m.MovieID=s.MovieID "
                + "WHERE t.Status='CONFIRMED' AND t.ConfirmedAt>=? AND t.ConfirmedAt<? "
                + "GROUP BY m.Title ORDER BY Revenue DESC,m.Title";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setTimestamp(1, java.sql.Timestamp.valueOf(from.atStartOfDay()));
            p.setTimestamp(2, java.sql.Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = p.executeQuery()) {
                List<MovieSales> rows = new ArrayList<>();
                while (rs.next()) rows.add(new MovieSales(rs.getString("Title"), rs.getInt("Tickets"), rs.getBigDecimal("Revenue").doubleValue()));
                return rows;
            }
        } catch (SQLException ex) { throw new DatabaseException("tổng hợp phim bán chạy", ex); }
    }
}
