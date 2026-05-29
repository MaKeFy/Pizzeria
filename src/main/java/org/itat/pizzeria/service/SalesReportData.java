package org.itat.pizzeria.service;

import java.util.List;

public record SalesReportData(
        List<SalesSlice> pizzaSalesToday,
        List<SalesSlice> dailyRevenue,
        int totalRevenueToday,
        int confirmedOrdersToday) {

    public record SalesSlice(String label, int quantity, int revenue) {
    }
}
