package model;

public class MovieSales {
    private final String title;
    private final int tickets;
    private final double revenue;

    public MovieSales(String title, int tickets, double revenue) {
        this.title = title;
        this.tickets = tickets;
        this.revenue = revenue;
    }

    public String getTitle() { return title; }
    public int getTickets() { return tickets; }
    public double getRevenue() { return revenue; }
}
