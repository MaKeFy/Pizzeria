package org.itat.pizzeria.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.atomic.AtomicReference;

import org.itat.pizzeria.model.OrderStatus;
import org.itat.pizzeria.model.PizzaOrder;
import org.itat.pizzeria.repository.PizzaOrderRepository;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

@Service
public class PizzaOrderService {

    public static final int MAX_ORDERS_PER_HOUR = 10;
    private static final List<OrderStatus> ACTIVE_ORDER_STATUSES = List.of(
            OrderStatus.PENDIENTE_PAGO,
            OrderStatus.RECIBIDO);
    private static final Map<String, Integer> PIZZA_PRICES = Map.of(
            "Suprema ITAT", 189,
            "Pepperoni clasica", 159,
            "Hawaiana", 149,
            "Vegetariana", 145,
            "Mexicana", 169);

    private final PizzaOrderRepository pizzaOrderRepository;
    private final ExecutorService orderExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private final ReentrantLock orderCreationLock = new ReentrantLock();
    private final AtomicReference<String> lastProcessingThread = new AtomicReference<>("Sin pedidos procesados");

    public PizzaOrderService(PizzaOrderRepository pizzaOrderRepository) {
        if (pizzaOrderRepository == null) {
            throw new IllegalArgumentException("El repositorio de pedidos no puede ser nulo.");
        }
        this.pizzaOrderRepository = pizzaOrderRepository;
    }

    public PizzaOrder prepareOrder(PizzaOrder pizzaOrder) {
        if (pizzaOrder == null) {
            throw new IllegalArgumentException("El pedido no puede ser nulo.");
        }

        return joinOrderFuture(CompletableFuture.supplyAsync(() -> prepareOrderOnVirtualThread(pizzaOrder),
                orderExecutor));
    }

    private PizzaOrder prepareOrderOnVirtualThread(PizzaOrder pizzaOrder) {
        lastProcessingThread.set(Thread.currentThread().toString());
        LocalDateTime now = LocalDateTime.now();
        orderCreationLock.lock();
        try {
            long currentHourOrders = countActiveOrdersForHour(now);
            if (currentHourOrders >= MAX_ORDERS_PER_HOUR) {
                throw new OrderRequestException("Limite de pedidos maximos por hora alcanzado.");
            }

            if (pizzaOrder.getId() != null && pizzaOrder.getId().isBlank()) {
                pizzaOrder.setId(null);
            }
            pizzaOrder.setRequestedAt(now);
            pizzaOrder.setCreatedAt(now);
            pizzaOrder.setUpdatedAt(now);
            pizzaOrder.setStatus(OrderStatus.PENDIENTE_PAGO);
            return pizzaOrderRepository.save(pizzaOrder);
        } finally {
            orderCreationLock.unlock();
        }
    }

    public PizzaOrder updatePendingOrder(String orderId, PizzaOrder updatedOrder) {
        if (orderId == null || orderId.isBlank() || updatedOrder == null) {
            throw new IllegalArgumentException("El pedido pendiente y sus datos son obligatorios.");
        }

        PizzaOrder existingOrder = findOrder(orderId);
        if (existingOrder.getStatus() != OrderStatus.PENDIENTE_PAGO) {
            throw new OrderRequestException("Solo se pueden editar pedidos pendientes de pago.");
        }

        existingOrder.setCustomerName(updatedOrder.getCustomerName());
        existingOrder.setPhone(updatedOrder.getPhone());
        existingOrder.setDeliveryAddress(updatedOrder.getDeliveryAddress());
        existingOrder.setPizzaType(updatedOrder.getPizzaType());
        existingOrder.setQuantity(updatedOrder.getQuantity());
        existingOrder.setNotes(updatedOrder.getNotes());
        existingOrder.setUpdatedAt(LocalDateTime.now());
        return pizzaOrderRepository.save(existingOrder);
    }

    public void cancelPendingOrder(String orderId) {
        PizzaOrder existingOrder = findOrder(orderId);
        if (existingOrder.getStatus() != OrderStatus.PENDIENTE_PAGO) {
            throw new OrderRequestException("Solo se pueden cancelar pedidos pendientes de pago.");
        }
        pizzaOrderRepository.delete(existingOrder);
    }

    public PizzaOrder confirmPayment(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("El identificador del pedido es obligatorio.");
        }

        return joinOrderFuture(CompletableFuture.supplyAsync(() -> confirmPaymentOnVirtualThread(orderId),
                orderExecutor));
    }

    public PizzaOrder findOrder(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("El identificador del pedido es obligatorio.");
        }
        return pizzaOrderRepository.findById(orderId)
                .orElseThrow(() -> new OrderRequestException("No se encontro el pedido solicitado."));
    }

    public int calculateTotal(PizzaOrder pizzaOrder) {
        if (pizzaOrder == null) {
            return 0;
        }
        return PIZZA_PRICES.getOrDefault(pizzaOrder.getPizzaType(), 0) * pizzaOrder.getQuantity();
    }

    public int getUnitPrice(String pizzaType) {
        return PIZZA_PRICES.getOrDefault(pizzaType, 0);
    }

    public List<PizzaOrder> getTodayConfirmedOrders() {
        LocalDate today = LocalDate.now();
        return getPaidOrdersBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    }

    public List<PizzaOrder> getConfirmedOrdersBetween(LocalDateTime start, LocalDateTime end) {
        return pizzaOrderRepository.findByRequestedAtBetweenAndStatus(start, end, OrderStatus.RECIBIDO);
    }

    public List<PizzaOrder> getPaidOrdersBetween(LocalDateTime start, LocalDateTime end) {
        return pizzaOrderRepository.findByPaidAtBetweenAndStatus(start, end, OrderStatus.RECIBIDO);
    }

    private PizzaOrder confirmPaymentOnVirtualThread(String orderId) {
        lastProcessingThread.set(Thread.currentThread().toString());
        LocalDateTime requestedAt = LocalDateTime.now();

        CompletableFuture<Long> hourlyCapacityAnalysis = CompletableFuture.supplyAsync(
                () -> countActiveOrdersForHour(requestedAt), orderExecutor);

        long currentHourOrders = hourlyCapacityAnalysis.join();

        if (currentHourOrders >= MAX_ORDERS_PER_HOUR) {
            throw new OrderRequestException("Se alcanzo el limite de 10 pedidos por hora. Intenta en la siguiente hora.");
        }

        orderCreationLock.lock();
        try {
            PizzaOrder existingOrder = findOrder(orderId);
            if (existingOrder.getStatus() != OrderStatus.PENDIENTE_PAGO) {
                throw new OrderRequestException("Este pedido ya fue procesado o cancelado.");
            }

            long refreshedHourOrders = countActiveOrdersForHour(requestedAt);
            if (refreshedHourOrders >= MAX_ORDERS_PER_HOUR) {
                throw new OrderRequestException("Se alcanzo el limite de 10 pedidos por hora. Intenta en la siguiente hora.");
            }

            existingOrder.setRequestedAt(requestedAt);
            existingOrder.setUpdatedAt(requestedAt);
            existingOrder.setPaidAt(requestedAt);
            existingOrder.setStatus(OrderStatus.RECIBIDO);
            return pizzaOrderRepository.save(existingOrder);
        } finally {
            orderCreationLock.unlock();
        }
    }

    private PizzaOrder joinOrderFuture(CompletableFuture<PizzaOrder> future) {
        try {
            return future.join();
        } catch (CompletionException exception) {
            if (exception.getCause() instanceof OrderRequestException orderRequestException) {
                throw orderRequestException;
            }
            throw exception;
        }
    }

    public OrderStats getStats() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        long todayOrders = pizzaOrderRepository.countByRequestedAtBetweenAndStatusIn(todayStart, tomorrowStart,
                ACTIVE_ORDER_STATUSES);
        long currentHourOrders = countActiveOrdersForHour(now);
        int remainingThisHour = (int) Math.max(0, MAX_ORDERS_PER_HOUR - currentHourOrders);
        SalesReportData reportData = getSalesReportData();

        return new OrderStats(
                todayOrders,
                currentHourOrders,
                MAX_ORDERS_PER_HOUR,
                remainingThisHour,
                true,
                lastProcessingThread.get(),
                pizzaOrderRepository.findTop5ByStatusInOrderByCreatedAtDesc(ACTIVE_ORDER_STATUSES),
                reportData.pizzaSalesToday(),
                reportData.dailyRevenue());
    }

    public SalesReportData getSalesReportData() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        List<PizzaOrder> todayPaidOrders = getPaidOrdersBetween(todayStart, tomorrowStart);
        List<PizzaOrder> recentPaidOrders = getPaidOrdersBetween(today.minusDays(6).atStartOfDay(), tomorrowStart);
        int totalRevenueToday = todayPaidOrders.stream().mapToInt(this::calculateTotal).sum();

        return new SalesReportData(
                buildSalesByPizza(todayPaidOrders),
                buildDailyRevenue(recentPaidOrders, today.minusDays(6), today),
                totalRevenueToday,
                todayPaidOrders.size());
    }

    private long countActiveOrdersForHour(LocalDateTime dateTime) {
        LocalDateTime hourStart = dateTime.truncatedTo(ChronoUnit.HOURS);
        LocalDateTime nextHour = hourStart.plusHours(1);
        return pizzaOrderRepository.countByRequestedAtBetweenAndStatusIn(hourStart, nextHour, ACTIVE_ORDER_STATUSES);
    }

    private long countConfirmedOrdersForHour(LocalDateTime dateTime) {
        LocalDateTime hourStart = dateTime.truncatedTo(ChronoUnit.HOURS);
        LocalDateTime nextHour = hourStart.plusHours(1);
        return pizzaOrderRepository.countByRequestedAtBetweenAndStatus(hourStart, nextHour, OrderStatus.RECIBIDO);
    }

    private List<SalesSlice> buildSalesByPizza(List<PizzaOrder> orders) {
        Map<String, SalesSliceAccumulator> sales = new LinkedHashMap<>();
        for (PizzaOrder order : orders) {
            String pizzaType = order.getPizzaType();
            int unitPrice = PIZZA_PRICES.getOrDefault(pizzaType, 0);
            SalesSliceAccumulator accumulator = sales.computeIfAbsent(pizzaType, key -> new SalesSliceAccumulator());
            accumulator.quantity += order.getQuantity();
            accumulator.revenue += unitPrice * order.getQuantity();
        }

        return sales.entrySet().stream()
                .map(entry -> new SalesSlice(entry.getKey(), entry.getValue().quantity, entry.getValue().revenue))
                .toList();
    }

    private List<SalesSlice> buildDailyRevenue(List<PizzaOrder> orders, LocalDate start, LocalDate end) {
        Map<LocalDate, Integer> revenueByDay = new LinkedHashMap<>();
        LocalDate current = start;
        while (!current.isAfter(end)) {
            revenueByDay.put(current, 0);
            current = current.plusDays(1);
        }

        for (PizzaOrder order : orders) {
            if (order.getPaidAt() == null) {
                continue;
            }
            LocalDate paidDate = order.getPaidAt().toLocalDate();
            revenueByDay.computeIfPresent(paidDate, (date, revenue) -> revenue + calculateTotal(order));
        }

        return revenueByDay.entrySet().stream()
                .map(entry -> new SalesSlice(entry.getKey().toString(), 0, entry.getValue()))
                .toList();
    }

    @PreDestroy
    public void shutdownExecutor() {
        orderExecutor.shutdown();
    }

    private static class SalesSliceAccumulator {
        private int quantity;
        private int revenue;
    }
}
