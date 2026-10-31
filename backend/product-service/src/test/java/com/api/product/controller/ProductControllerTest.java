package com.api.product.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;

import com.api.product.dto.ProductRequest;
import com.api.product.dto.ProductResponse;
import com.api.product.service.ProductService;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock
    private ProductService service;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ProductController controller;

    @Test
    void list_delegatesPageableAndWrapsProductsInPagedModel() {
        var pageable = PageRequest.of(1, 5);
        var response = productResponse("product-1", "seller-1");
        when(service.list(pageable)).thenReturn(new PageImpl<>(List.of(response), pageable, 1));

        var result = controller.list(pageable);

        assertEquals(List.of(response), result.getContent());
        verify(service).list(pageable);
    }

    @Test
    void mine_usesAuthenticatedUser() {
        var pageable = PageRequest.of(0, 20);
        var response = productResponse("product-1", "seller-1");
        when(authentication.getName()).thenReturn("seller-1");
        when(service.listMine("seller-1", pageable)).thenReturn(new PageImpl<>(List.of(response), pageable, 1));

        var result = controller.mine(authentication, pageable);

        assertEquals(List.of(response), result.getContent());
        verify(service).listMine("seller-1", pageable);
    }

    @Test
    void get_delegatesProductId() {
        var expected = productResponse("product-1", "seller-1");
        when(service.get("product-1")).thenReturn(expected);

        assertSame(expected, controller.get("product-1"));
        verify(service).get("product-1");
    }

    @Test
    void owner_returnsOwnerIdAsResponseMap() {
        when(service.ownerOf("product-1")).thenReturn("seller-1");

        assertEquals(Map.of("userId", "seller-1"), controller.owner("product-1"));
        verify(service).ownerOf("product-1");
    }

    @Test
    void create_delegatesRequestAndAuthenticatedUser() {
        var request = request();
        var expected = productResponse("product-1", "seller-1");
        when(authentication.getName()).thenReturn("seller-1");
        when(service.create(request, "seller-1")).thenReturn(expected);

        assertSame(expected, controller.create(request, authentication));
        verify(service).create(request, "seller-1");
    }

    @Test
    void update_delegatesIdRequestAndAuthenticatedUser() {
        var request = request();
        var expected = productResponse("product-1", "seller-1");
        when(authentication.getName()).thenReturn("seller-1");
        when(service.update("product-1", request, "seller-1")).thenReturn(expected);

        assertSame(expected, controller.update("product-1", request, authentication));
        verify(service).update("product-1", request, "seller-1");
    }

    @Test
    void delete_delegatesIdAndAuthenticatedUser() {
        when(authentication.getName()).thenReturn("seller-1");

        controller.delete("product-1", authentication);

        verify(service).delete("product-1", "seller-1");
    }

    private static ProductRequest request() {
        return new ProductRequest("Keyboard", "Mechanical keyboard", 99.99, 3L);
    }

    private static ProductResponse productResponse(String id, String userId) {
        return new ProductResponse(id, "Keyboard", "Mechanical keyboard", 99.99, 3L, userId,
                List.of("https://cdn.example/keyboard.png"), Instant.EPOCH, Instant.EPOCH);
    }
}
