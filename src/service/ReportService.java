package service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.DashboardSummary;
import model.MovieSales;
import model.RevenueRow;
import model.Ticket;
import util.AppException;

/** Xử lý thống kê và báo cáo. */
public class ReportService {

    // Lấy thời điểm doanh thu của vé
    private LocalDateTime revenueTime(Ticket t) {

        if (t.getPaidAt() != null) {
            return t.getPaidAt();
        }

        // Hỗ trợ vé mẫu đã thanh toán từ trước
        return t.getCreatedAt();
    }

    // Thống kê tổng quan
    public DashboardSummary getDashboard() throws AppException {

        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);

        int tickets = 0;
        int todayTickets = 0;

        double revenue = 0;
        double todayRevenue = 0;
        double monthRevenue = 0;

        for (Ticket t : SampleData.TICKETS) {

            if (!"CONFIRMED".equals(t.getStatus())) {
                continue;
            }

            tickets++;
            revenue += t.getTotalAmount();

            LocalDateTime time = revenueTime(t);

            if (time == null) {
                continue;
            }

            LocalDate day = time.toLocalDate();

            if (day.equals(today)) {
                todayTickets++;
                todayRevenue += t.getTotalAmount();
            }

            if (YearMonth.from(day).equals(month)) {
                monthRevenue += t.getTotalAmount();
            }
        }

        // Đếm phim đang hoạt động
        int movies = 0;

        for (var m : SampleData.MOVIES) {
            if (m.isActive()) {
                movies++;
            }
        }

        // Đếm khách hàng
        int customers = 0;

        for (var u : SampleData.USERS) {
            if ("CUSTOMER".equals(u.getRole())) {
                customers++;
            }
        }

        // Đếm suất chiếu sắp tới
        int upcoming = 0;
        LocalDateTime now = LocalDateTime.now();

        for (var s : SampleData.SHOWTIMES) {

            if (s.isActive()
                    && s.getStartTime() != null
                    && s.getStartTime().isAfter(now)) {

                upcoming++;
            }
        }

        return new DashboardSummary(
                movies,
                customers,
                tickets,
                revenue,
                todayTickets,
                todayRevenue,
                monthRevenue,
                upcoming
        );
    }

    // Thống kê doanh thu theo ngày
    public List<RevenueRow> getRevenueByDay(LocalDate from, LocalDate to)
            throws AppException {

        if (from == null || to == null) {
            throw new AppException(
                    "Vui lòng chọn khoảng thời gian.");
        }

        if (from.isAfter(to)) {
            throw new AppException(
                    "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        Map<LocalDate, Integer> counts = new LinkedHashMap<>();
        Map<LocalDate, Double> sums = new LinkedHashMap<>();

        // Khởi tạo tất cả các ngày trong khoảng
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            counts.put(d, 0);
            sums.put(d, 0.0);
        }

        // Tính số vé và doanh thu
        for (Ticket t : SampleData.TICKETS) {

            if (!"CONFIRMED".equals(t.getStatus())) {
                continue;
            }

            LocalDateTime time = revenueTime(t);

            if (time == null) {
                continue;
            }

            LocalDate day = time.toLocalDate();

            if (counts.containsKey(day)) {
                counts.put(day, counts.get(day) + 1);
                sums.put(day, sums.get(day) + t.getTotalAmount());
            }
        }

        List<RevenueRow> rows = new ArrayList<>();

        for (LocalDate d : counts.keySet()) {

            rows.add(new RevenueRow(
                    d.toString(),
                    counts.get(d),
                    sums.get(d)
            ));
        }

        return rows;
    }

    // Thống kê phim bán chạy
    public List<MovieSales> getTopMovies(LocalDate from, LocalDate to)
            throws AppException {

        if (from == null || to == null) {
            throw new AppException(
                    "Vui lòng chọn khoảng thời gian.");
        }

        if (from.isAfter(to)) {
            throw new AppException(
                    "Ngày bắt đầu không được sau ngày kết thúc.");
        }

        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Double> sums = new LinkedHashMap<>();

        for (Ticket t : SampleData.TICKETS) {

            if (!"CONFIRMED".equals(t.getStatus())) {
                continue;
            }

            LocalDateTime time = revenueTime(t);

            if (time == null) {
                continue;
            }

            LocalDate day = time.toLocalDate();

            if (day.isBefore(from) || day.isAfter(to)) {
                continue;
            }

            String title = t.getMovieTitle();

            counts.put(title, counts.getOrDefault(title, 0) + 1);
            sums.merge(title, t.getTotalAmount(), Double::sum);
        }

        List<MovieSales> rows = new ArrayList<>();

        for (String title : counts.keySet()) {

            rows.add(new MovieSales(
                    title,
                    counts.get(title),
                    sums.get(title)
            ));
        }

        rows.sort(
                Comparator.comparingDouble(MovieSales::getRevenue)
                        .reversed()
        );

        return rows;
    }
}