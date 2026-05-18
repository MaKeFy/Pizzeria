package org.itat.pizzeria.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.itat.pizzeria.model.OrderStatus;
import org.itat.pizzeria.model.PizzaOrder;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PizzaOrderRepository extends MongoRepository<PizzaOrder, String> {

    long countByRequestedAtBetweenAndStatus(LocalDateTime start, LocalDateTime end, OrderStatus status);

    long countByRequestedAtBetweenAndStatusIn(LocalDateTime start, LocalDateTime end, List<OrderStatus> statuses);

    List<PizzaOrder> findByRequestedAtBetweenAndStatus(LocalDateTime start, LocalDateTime end, OrderStatus status);

    List<PizzaOrder> findByRequestedAtBetweenAndStatusIn(LocalDateTime start, LocalDateTime end,
            List<OrderStatus> statuses);

    List<PizzaOrder> findByPaidAtBetweenAndStatus(LocalDateTime start, LocalDateTime end, OrderStatus status);

    List<PizzaOrder> findTop5ByStatusOrderByCreatedAtDesc(OrderStatus status);

    List<PizzaOrder> findTop5ByStatusInOrderByCreatedAtDesc(List<OrderStatus> statuses);
}
