package com.buy01.api_gateway.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;

import com.buy01.api_gateway.services.JwtService;

import reactor.core.publisher.Mono;

class JwtFilterTest {

    private RecordingGatewayFilterChain chain;
    private JwtFilter filter;

    @BeforeEach
    void setUp() {
        chain = new RecordingGatewayFilterChain();
        filter = configuredFilter(false);
    }

    @Test
    void forwardsRequestsWithoutAnAuthorizationHeaderUnchanged() {
        ServerWebExchange exchange = exchangeWithAuthorization(null);

        filter.filter(exchange, chain).block();

        assertSame(exchange, chain.forwardedExchange);
    }

    @Test
    void rejectsNonBearerAuthorizationHeaders() {
        ServerWebExchange exchange = exchangeWithAuthorization("Basic credentials");

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertNull(chain.forwardedExchange);
    }

    @Test
    void rejectsExpiredBearerTokens() {
        filter = configuredFilter(true);
        ServerWebExchange exchange = exchangeWithAuthorization("Bearer expired-token");

        filter.filter(exchange, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        assertNull(chain.forwardedExchange);
    }

    @Test
    void addsAuthenticatedUserHeadersBeforeForwardingTheRequest() {
        filter.filter(exchangeWithAuthorization("Bearer valid-token"), chain).block();

        ServerHttpRequest forwardedRequest = chain.forwardedExchange.getRequest();
        assertEquals("user-123", forwardedRequest.getHeaders().getFirst("X-User-Id"));
        assertEquals("SELLER", forwardedRequest.getHeaders().getFirst("X-User-Role"));
    }

    private JwtFilter configuredFilter(boolean expired) {
        JwtFilter jwtFilter = new JwtFilter(new TestJwtService(expired));
        ReflectionTestUtils.setField(jwtFilter, "AUTH_USER_ID_HEADER", "X-User-Id");
        ReflectionTestUtils.setField(jwtFilter, "AUTH_USER_ROLE_HEADER", "X-User-Role");
        return jwtFilter;
    }

    private ServerWebExchange exchangeWithAuthorization(String authorization) {
        MockServerHttpRequest.BaseBuilder<?> request = MockServerHttpRequest.get("/products");
        if (authorization != null) {
            request.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return MockServerWebExchange.from(request);
    }

    private static class RecordingGatewayFilterChain implements GatewayFilterChain {
        private ServerWebExchange forwardedExchange;

        @Override
        public Mono<Void> filter(ServerWebExchange exchange) {
            forwardedExchange = exchange;
            return Mono.empty();
        }
    }

    private static class TestJwtService extends JwtService {
        private final boolean expired;

        private TestJwtService(boolean expired) {
            this.expired = expired;
        }

        @Override
        public boolean isTokenExpired(String token) {
            return expired;
        }

        @Override
        public String extractId(String token) {
            return "user-123";
        }

        @Override
        public String extractRole(String token) {
            return "SELLER";
        }
    }
}
