package com.example.authservice.service.impl;

import com.example.authservice.request.LoginRequestDto;
import com.example.authservice.request.UserRegistrationDto;
import com.example.authservice.response.AuthSessionResponseDto;
import com.example.authservice.response.LoginResponseDto;
import com.example.authservice.response.SessionUserDto;
import com.example.authservice.service.UserService;
import com.example.authservice.util.KeycloakJwtMapper;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.AccessTokenResponse;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.ws.rs.WebApplicationException;

import java.util.Collections;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final Keycloak keycloak;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.resource}")
    private String clientId;

    @Value("${keycloak.credentials.secret}")
    private String clientSecret;

    @Value("${keycloak.auth-server-url}")
    private String serverUrl;

    @Override
    public AuthSessionResponseDto registerAndLogin(UserRegistrationDto dto) {
        if (dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }
        if (dto.getUsername() == null || dto.getUsername().isBlank()) {
            dto.setUsername(dto.getEmail().trim());
        }
        if (dto.getFirstName() == null) {
            dto.setFirstName("");
        }
        if (dto.getLastName() == null) {
            dto.setLastName("");
        }
        createUser(dto);
        return login(new LoginRequestDto(dto.getUsername(), dto.getPassword()));
    }

    @Override
    public void createUser(UserRegistrationDto dto) {
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(true);
        user.setUsername(dto.getUsername());
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());
        user.setEmail(dto.getEmail());
        user.setEmailVerified(true);
        user.setRequiredActions(Collections.emptyList());

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setTemporary(false);
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(dto.getPassword());
        user.setCredentials(Collections.singletonList(credential));

        UsersResource usersResource = keycloak.realm(realm).users();


        try (Response response = usersResource.create(user)) {
            if (response.getStatus() != 201) {
                log.error("Error creating user, status: {} body: {}", response.getStatus(), response.readEntity(String.class));
                throw new RuntimeException("Failed to create user in Keycloak");
            }
            log.info("User created successfully in Keycloak with username: {}", dto.getUsername());
        } catch (Exception e) {
            log.error("Exception when creating user: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    public AuthSessionResponseDto login(LoginRequestDto dto) {
        return buildSession(obtainTokens(dto));
    }

    private LoginResponseDto obtainTokens(LoginRequestDto dto) {
        try (Keycloak keycloakClient = KeycloakBuilder.builder()
                .serverUrl(serverUrl)
                .realm(realm)
                .clientId(clientId)
                .clientSecret(clientSecret)
                .username(dto.getUsername())
                .password(dto.getPassword())
                .grantType(OAuth2Constants.PASSWORD)
                .build()) {

            AccessTokenResponse accessTokenResponse = keycloakClient.tokenManager().getAccessToken();

            return LoginResponseDto.builder()
                    .accessToken(accessTokenResponse.getToken())
                    .refreshToken(accessTokenResponse.getRefreshToken())
                    .build();

        } catch (NotAuthorizedException e) {
            logKeycloakRefusal(dto.getUsername(), e);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials", e);
        } catch (WebApplicationException e) {
            int status = e.getResponse() != null ? e.getResponse().getStatus() : 0;
            String body = readKeycloakErrorBody(e);
            log.error("Keycloak token endpoint HTTP {} for user '{}': {}", status, dto.getUsername(), body);
            if (status == HttpStatus.UNAUTHORIZED.value()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials", e);
            }
            if (status == HttpStatus.BAD_REQUEST.value()
                    && body.toLowerCase().contains("account is not fully set up")) {
                log.warn(
                        "User '{}' must complete Keycloak account setup (required actions or temporary password).",
                        dto.getUsername());
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Tài khoản Keycloak chưa sẵn sàng đăng nhập: vào Keycloak Admin → realm → Users → chọn user → "
                                + "Required user actions: bỏ toàn bộ; tab Credentials: đặt lại mật khẩu và tắt Temporary.",
                        e);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Keycloak rejected token request: " + body, e);
        } catch (Exception e) {
            log.error("Login failed for user '{}': {}", dto.getUsername(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Login failed: " + e.getMessage(), e);
        }
    }

    private void logKeycloakRefusal(String username, NotAuthorizedException e) {
        String body = readKeycloakErrorBody(e);
        log.warn(
                "Keycloak 401 for user '{}'. Body: {}. Gợi ý: đúng username (thường không phải email nếu realm tắt đăng nhập bằng email), "
                        + "đúng mật khẩu, client '{}' bật 'Direct access grants', client secret khớp Keycloak.",
                username,
                body,
                clientId);
    }

    private static String readKeycloakErrorBody(WebApplicationException e) {
        Response r = e.getResponse();
        if (r == null) {
            return e.getMessage();
        }
        try {
            if (r.hasEntity()) {
                return r.readEntity(String.class);
            }
        } catch (Exception ignored) {
        } finally {
            try {
                r.close();
            } catch (Exception ignored) {
            }
        }
        return e.getMessage();
    }

    private AuthSessionResponseDto buildSession(LoginResponseDto tokens) {
        SessionUserDto user = KeycloakJwtMapper.toSessionUser(tokens.getAccessToken());
        return AuthSessionResponseDto.builder()
                .token(tokens.getAccessToken())
                .accessToken(tokens.getAccessToken())
                .refreshToken(tokens.getRefreshToken())
                .user(user)
                .build();
    }

}