package service;

import model.DashboardSummary;
import model.MovieSales;
import model.RevenueRow;
import model.Ticket;
import util.AppException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** STUB: số liệu thống kê trên dữ liệu mẫu. Chỉ tính vé đã thanh toán (CONFIRMED). */
public class ReportService {

    public DashboardSummary getDashboard() throws AppException {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        int tickets = 0, todayTickets = 0;
        double revenue = 0, todayRevenue = 0, monthRevenue = 0;
        for (Ticket t : SampleData.TICKETS) {
            if (!"CONFIRMED".equals(t.getStatus())) continue;
            tickets++;
            revenue += t.getTotalAmount();
            LocalDate day = t.getCreatedAt().toLocalDate();
            if (day.equals(today)) {
                todayTickets++;
                todayRevenue += t.getTotalAmount();
            }
            if (YearMonth.from(day).equals(month)) monthRevenue += t.getTotalAmount();
        }
        int movies = 0;
        for (var m : SampleData.MOVIES) if (m.isActive()) movies++;
        int customers = 0;
        for (var u : SampleData.USERS) if ("CUSTOMER".equals(u.getRole())) customers++;
        int upcoming = 0;
        for (var s : SampleData.SHOWTIMES) {
            if (s.isActive() && s.getStartTime().isAfter(java.time.LocalDateTime.now())) upcoming++;
        }
        return new DashboardSummary(movies, customers, tickets, revenue, todayTickets, todayRevenue,
                monthRevenue, upcoming);
    }

    /** Vé và doanh thu theo từng ngày trong khoảng, kể cả ngày không có vé. */
    public List<RevenueRow> getRevenueByDay(LocalDate from, LocalDate to) throws AppException {
        Map<LocalDate, int[]> counts = new LinkedHashMap<>();
        Map<LocalDate, Double> sums = new LinkedHashMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            counts.put(d, new int[1]);
            sums.put(d, 0.0);
        }
        for (Ticket t : SampleData.TICKETS) {
            if (!"CONFIRMED".equals(t.getStatus())) continue;
            LocalDate day = t.getCreatedAt().toLocalDate();
            if (counts.containsKey(day)) {
                counts.get(day)[0]++;
                sums.put(day, sums.get(day) + t.getTotalAmount());
            }
        }
        List<RevenueRow> rows = new ArrayList<>();
        for (LocalDate d : counts.keySet()) {
            rows.add(new RevenueRow(d.toString(), counts.get(d)[0], sums.get(d)));
        }
        return rows;
    }

    /** Phim bán chạy trong khoảng, sắp theo doanh thu giảm dần. */
    public List<MovieSales> getTopMovies(LocalDate from, LocalDate to) throws AppException {
        Map<String, int[]> counts = new LinkedHashMap<>();
        Map<String, Double> sums = new LinkedHashMap<>();
        for (Ticket t : SampleData.TICKETS) {
            if (!"CONFIRMED".equals(t.getStatus())) continue;
            LocalDate day = t.getCreatedAt().toLocalDate();
            if (day.isBefore(from) || day.isAfter(to)) continue;
            counts.computeIfAbsent(t.getMovieTitle(), k -> new int[1])[0]++;
            sums.merge(t.getMovieTitle(), t.getTotalAmount(), Double::sum);
        }
        List<MovieSales> rows = new ArrayList<>();
        for (String title : counts.keySet()) {
            rows.add(new MovieSales(title, counts.get(title)[0], sums.get(title)));
        }
        rows.sort((a, b) -> Double.compare(b.getRevenue(), a.getRevenue()));
        return rows;
    }
}
