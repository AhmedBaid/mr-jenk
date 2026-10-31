package com.buy01.api_gateway.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.ConnectException;
import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.resource.NoResourceFoundException;

import io.jsonwebtoken.MalformedJwtException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsServiceConnectionFailuresToServiceUnavailable() {
        ResponseEntity<ProblemDetail> response = handler.ServiceNotAvailable(new ConnectException("user service unavailable"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("user service unavailable", response.getBody().getDetail());
    }

    @Test
    void mapsMissingResourcesToNotFound() {
        ResponseEntity<ProblemDetail> response = handler.LoginInvalidCred(new NoResourceFoundException(URI.create("/missing"), "GET"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void mapsMalformedTokensToUnauthorized() {
        ResponseEntity<ProblemDetail> response = handler.JWTExpired(new MalformedJwtException("invalid token"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("invalid token", response.getBody().getDetail());
    }
}
