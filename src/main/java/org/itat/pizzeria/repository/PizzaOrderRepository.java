package org.itat.pizzeria.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.itat.pizzeria.model.OrderStatus;
import org.itat.pizzeria.model.PizzaOrder;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PizzaOrderRepository extends MongoRepository<PizzaOrder, String> {

    long countByRequestedAtBetweenAndStatusIn(LocalDateTime start, LocalDateTime end, List<OrderStatus> statuses);

    List<PizzaOrder> findByPaidAtBetweenAndStatus(LocalDateTime start, LocalDateTime end, OrderStatus status);

    List<PizzaOrder> findTop5ByStatusInOrderByCreatedAtDesc(List<OrderStatus> statuses);
}
