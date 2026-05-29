package org.itat.pizzeria.service;

import java.time.LocalDateTime;

import org.itat.pizzeria.model.UserRegistration;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.stereotype.Service;

@Service
public class UserRegistrationService {

    private final MongoOperations mongoOperations;

    /**
     * Crea el servicio de registro de usuarios con el repositorio requerido.
     *
     * @param mongoOperations operaciones de MongoDB usadas para guardar registros.
     * @exception IllegalArgumentException si el repositorio recibido es nulo.
     */
    public UserRegistrationService(MongoOperations mongoOperations) {
        if (mongoOperations == null) {
            throw new IllegalArgumentException("Las operaciones de MongoDB no pueden ser nulas.");
        }
        this.mongoOperations = mongoOperations;
    }

    /**
     * Registra un usuario asignando la fecha y hora actual antes de guardarlo.
     *
     * @param userRegistration datos del usuario que se desea registrar.
     * @return registro guardado con su identificador y fecha de creacion.
     * @exception IllegalArgumentException si los datos del usuario son nulos.
     */
    public UserRegistration register(UserRegistration userRegistration) {
        if (userRegistration == null) {
            throw new IllegalArgumentException("El registro de usuario no puede ser nulo.");
        }
        userRegistration.setCreatedAt(LocalDateTime.now());
        return mongoOperations.save(userRegistration);
    }
}
