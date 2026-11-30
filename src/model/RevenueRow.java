package model;

public class RevenueRow {
    private final String label;
    private final int tickets;
    private final double revenue;

    public RevenueRow(String label, int tickets, double revenue) {
        this.label = label;
        this.tickets = tickets;
        this.revenue = revenue;
    }

    public String getLabel() { return label; }
    public int getTickets() { return tickets; }
    public double getRevenue() { return revenue; }
}
