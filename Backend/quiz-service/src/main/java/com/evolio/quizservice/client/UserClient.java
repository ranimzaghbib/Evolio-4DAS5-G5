package com.evolio.quizservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Client OpenFeign (communication SYNCHRONE n°2) : "UserService" est le nom enregistré dans Eureka
@FeignClient(name = "UserService", path = "/api/users")
public interface UserClient {

    // = GET http://UserService/api/users/{id}   (id = UUID de l'étudiant)
    @GetMapping("/{id}")
    UserDTO getUserById(@PathVariable("id") String id);
}
