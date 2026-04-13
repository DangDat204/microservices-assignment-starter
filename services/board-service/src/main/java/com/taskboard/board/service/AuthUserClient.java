package com.taskboard.board.service;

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
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthUserClient {

    private final RestTemplate restTemplate;

    @Value("${auth.service.url:${AUTH_SERVICE_URL:http://localhost:8081}}")
    private String authServiceUrl;

    public Optional<Long> getUserIdByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return Optional.empty();
        }

        String encodedUsername = UriUtils.encodePathSegment(username.trim(), StandardCharsets.UTF_8);
        String url = authServiceUrl + "/api/auth/user/username/" + encodedUsername;

        try {
            ResponseEntity<ApiResponse<UserDto>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {
                    }
            );

            ApiResponse<UserDto> body = response.getBody();
            if (body == null || !body.isSuccess() || body.getData() == null || body.getData().getId() == null) {
                return Optional.empty();
            }

            return Optional.of(body.getData().getId());
        } catch (RestClientException ex) {
            log.warn("Cannot fetch user by username from auth-service. username={}, reason={}", username, ex.getMessage());
            return Optional.empty();
        }
    }
}
