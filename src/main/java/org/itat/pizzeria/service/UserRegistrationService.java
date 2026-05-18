package org.itat.pizzeria.service;

import java.time.LocalDateTime;

import org.itat.pizzeria.model.UserRegistration;
import org.itat.pizzeria.repository.UserRegistrationRepository;
import org.springframework.stereotype.Service;

@Service
public class UserRegistrationService {

    private final UserRegistrationRepository userRegistrationRepository;

    /**
     * Crea el servicio de registro de usuarios con el repositorio requerido.
     *
     * @param userRegistrationRepository repositorio usado para guardar los registros
     *                                  de usuarios.
     * @exception IllegalArgumentException si el repositorio recibido es nulo.
     */
    public UserRegistrationService(UserRegistrationRepository userRegistrationRepository) {
        if (userRegistrationRepository == null) {
            throw new IllegalArgumentException("El repositorio de registros no puede ser nulo.");
        }
        this.userRegistrationRepository = userRegistrationRepository;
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
        return userRegistrationRepository.save(userRegistration);
    }
}
