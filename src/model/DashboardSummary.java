package model;

public class DashboardSummary {
    private final int totalMovies;
    private final int totalCustomers;
    private final int totalTickets;
    private final double totalRevenue;
    private final int todayTickets;
    private final double todayRevenue;
    private final double monthRevenue;
    private final int upcomingShowtimes;

    public DashboardSummary(int totalMovies, int totalCustomers, int totalTickets, double totalRevenue,
                            int todayTickets, double todayRevenue, double monthRevenue, int upcomingShowtimes) {
        this.totalMovies = totalMovies;
        this.totalCustomers = totalCustomers;
        this.totalTickets = totalTickets;
        this.totalRevenue = totalRevenue;
        this.todayTickets = todayTickets;
        this.todayRevenue = todayRevenue;
        this.monthRevenue = monthRevenue;
        this.upcomingShowtimes = upcomingShowtimes;
    }

    public int getTotalMovies() { return totalMovies; }
    public int getTotalCustomers() { return totalCustomers; }
    public int getTotalTickets() { return totalTickets; }
    public double getTotalRevenue() { return totalRevenue; }
    public int getTodayTickets() { return todayTickets; }
    public double getTodayRevenue() { return todayRevenue; }
    public double getMonthRevenue() { return monthRevenue; }
    public int getUpcomingShowtimes() { return upcomingShowtimes; }
}
