package com.evolio.courseservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Client OpenFeign : "USERSERVICE" est le nom enregistré dans Eureka (aucune URL en dur)
@FeignClient(name = "USERSERVICE", path = "/api/users", configuration = FeignTokenInterceptor.class)
public interface UserClient {

    // La personne connectée (d'après son jeton)
    @GetMapping("/me")
    UserDTO getMe();

    @GetMapping("/{id}")
    UserDTO getUserById(@PathVariable("id") String id);
}
