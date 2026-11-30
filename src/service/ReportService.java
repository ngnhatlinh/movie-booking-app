package service;

import dao.ReportDAO;
import java.time.LocalDate;
import java.util.List;
import model.DashboardSummary;
import model.MovieSales;
import model.RevenueRow;
import util.AppException;

/** Xử lý thống kê và báo cáo. */
public class ReportService {

    private final ReportDAO reportDAO = new ReportDAO();

    // Thống kê tổng quan
    public DashboardSummary getDashboard() throws AppException {
        return reportDAO.getDashboard(LocalDate.now());
    }

    // Thống kê doanh thu theo ngày
    public List<RevenueRow> getRevenueByDay(LocalDate from, LocalDate to)
            throws AppException {

        validateDateRange(from, to);

        return reportDAO.getRevenueByDay(from, to);
    }

    // Thống kê phim bán chạy
    public List<MovieSales> getTopMovies(LocalDate from, LocalDate to)
            throws AppException {

        validateDateRange(from, to);

        return reportDAO.getTopMovies(from, to);
    }

    // Kiểm tra khoảng thời gian
    private void validateDateRange(LocalDate from, LocalDate to)
            throws AppException {

        if (from == null || to == null) {
            throw new AppException(
                    "Vui lòng chọn khoảng thời gian.");
        }

        if (from.isAfter(to)) {
            throw new AppException(
                    "Ngày bắt đầu không được sau ngày kết thúc.");
        }
    }
}