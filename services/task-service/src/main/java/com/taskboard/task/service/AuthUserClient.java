package com.taskboard.task.service;

import com.taskboard.shared.dto.ApiResponse;
import com.taskboard.shared.dto.UserDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthUserClient {

    private final RestTemplate restTemplate;

    @Value("${auth.service.url:${AUTH_SERVICE_URL:http://localhost:8081}}")
    private String authServiceUrl;

    public Optional<UserDto> getUserById(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }

        String url = authServiceUrl + "/api/auth/user/" + userId;
        try {
            ResponseEntity<ApiResponse<UserDto>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {
                    }
            );

            ApiResponse<UserDto> body = response.getBody();
            if (body == null || !body.isSuccess() || body.getData() == null) {
                return Optional.empty();
            }

            return Optional.of(body.getData());
        } catch (RestClientException ex) {
            log.warn("Cannot fetch user from auth-service. userId={}, reason={}", userId, ex.getMessage());
            return Optional.empty();
        }
    }
}