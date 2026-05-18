package org.itat.pizzeria.service;

import java.util.List;

import org.itat.pizzeria.model.PizzaOrder;

public record OrderStats(
        long todayOrders,
        long currentHourOrders,
        int hourlyLimit,
        int remainingThisHour,
        boolean serviceOpen,
        String lastProcessingThread,
        List<PizzaOrder> latestOrders,
        List<SalesSlice> pizzaSalesToday,
        List<SalesSlice> dailyRevenue) {
}
