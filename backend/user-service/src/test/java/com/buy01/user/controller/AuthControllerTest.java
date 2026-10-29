package com.buy01.user.controller;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.buy01.user.DTO.AuthDTO.AuthResponse;
import com.buy01.user.DTO.AuthDTO.LoginRequest;
import com.buy01.user.DTO.AuthDTO.RegisterRequest;
import com.buy01.user.model.Role;
import com.buy01.user.services.AuthService;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerController_delegatesRequestAndReturnsServiceResponse() {
        RegisterRequest request = new RegisterRequest("Ahmed", "ahmed@example.com", "password", Role.CLIENT, "avatar");
        ResponseEntity<AuthResponse> expected = ResponseEntity.ok(new AuthResponse(
                "user-1", "Ahmed", "ahmed@example.com", Role.CLIENT, "avatar", "token"));
        when(authService.registerService(request)).thenReturn(expected);

        ResponseEntity<AuthResponse> actual = authController.registerController(request);

        assertSame(expected, actual);
        verify(authService).registerService(request);
    }

    @Test
    void loginController_delegatesRequestAndReturnsServiceResponse() {
        LoginRequest request = new LoginRequest("ahmed@example.com", "password");
        ResponseEntity<AuthResponse> expected = ResponseEntity.ok(new AuthResponse(
                "user-1", "Ahmed", "ahmed@example.com", Role.CLIENT, "avatar", "token"));
        when(authService.loginService(request)).thenReturn(expected);

        ResponseEntity<AuthResponse> actual = authController.loginController(request);

        assertSame(expected, actual);
        verify(authService).loginService(request);
    }
}
