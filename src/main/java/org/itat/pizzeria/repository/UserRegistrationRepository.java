package org.itat.pizzeria.repository;

import org.itat.pizzeria.model.UserRegistration;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserRegistrationRepository extends MongoRepository<UserRegistration, String> {
}
