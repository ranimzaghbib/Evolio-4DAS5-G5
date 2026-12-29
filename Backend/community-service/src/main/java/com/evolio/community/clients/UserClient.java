package com.evolio.community.clients;

import com.evolio.community.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

/**
 * Communication synchrone avec le MS user (via Eureka, sans passer par la gateway).
 * name = spring.application.name du MS user, réglable dans application.properties.
 */
@FeignClient(name = "${community.user-service.name}")
public interface UserClient {

    // UserController du MS user : @RequestMapping("/api/users") + @GetMapping("/{id}")
    @GetMapping("/api/users/{id}")
    UserDTO getUserById(@PathVariable("id") UUID id);
}
