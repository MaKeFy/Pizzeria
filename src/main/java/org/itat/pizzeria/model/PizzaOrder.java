package org.itat.pizzeria.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Document(collection = "pedidos")
public class PizzaOrder {

    @Id
    private String id;

    @NotBlank(message = "El nombre del cliente es obligatorio.")
    @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres.")
    private String customerName;

    @NotBlank(message = "El telefono es obligatorio.")
    @Size(min = 8, max = 20, message = "El telefono debe tener entre 8 y 20 caracteres.")
    private String phone;

    @NotBlank(message = "La direccion de entrega es obligatoria.")
    @Size(min = 5, max = 120, message = "La direccion debe tener entre 5 y 120 caracteres.")
    private String deliveryAddress;

    @NotBlank(message = "Selecciona el tipo de pizza.")
    @Size(min = 3, max = 60, message = "El tipo de pizza debe tener entre 3 y 60 caracteres.")
    private String pizzaType;

    @Min(value = 1, message = "El pedido debe incluir al menos una pizza.")
    @Max(value = 20, message = "No se pueden pedir mas de 20 pizzas en una sola solicitud.")
    private int quantity = 1;

    @Size(max = 180, message = "Las notas no pueden superar 180 caracteres.")
    private String notes;

    private LocalDateTime requestedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime paidAt;
    private OrderStatus status;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public String getPizzaType() {
        return pizzaType;
    }

    public void setPizzaType(String pizzaType) {
        this.pizzaType = pizzaType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
