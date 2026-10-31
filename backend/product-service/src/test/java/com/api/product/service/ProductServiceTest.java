package com.api.product.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.api.product.client.MediaClient;
import com.api.product.dto.ProductRequest;
import com.api.product.exception.ProductNotFoundException;
import com.api.product.model.Product;
import com.api.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @Mock
    private MediaClient mediaClient;

    @InjectMocks
    private ProductService service;

    @Test
    void create_trimsNameAndAssignsSeller() {
        var request = new ProductRequest("  Keyboard  ", "Mechanical keyboard", 99.99, 3L);
        when(repository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId("product-1");
            return product;
        });

        var result = service.create(request, "seller-1");

        var saved = ArgumentCaptor.forClass(Product.class);
        verify(repository).save(saved.capture());
        assertEquals("Keyboard", saved.getValue().getName());
        assertEquals("Mechanical keyboard", saved.getValue().getDescription());
        assertEquals(99.99, saved.getValue().getPrice());
        assertEquals(3L, saved.getValue().getQuantity());
        assertEquals("seller-1", saved.getValue().getUserId());
        assertEquals("product-1", result.id());
        assertEquals(List.of(), result.imageUrls());
    }

    @Test
    void list_mapsProductsAndTheirImages() {
        var pageable = PageRequest.of(0, 2);
        var first = product("product-1", "seller-1");
        var second = product("product-2", "seller-2");
        when(repository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(first, second), pageable, 2));
        when(mediaClient.imageUrls(List.of("product-1", "product-2")))
                .thenReturn(Map.of("product-1", List.of("https://cdn.example/one.png")));

        var result = service.list(pageable);

        assertEquals(2, result.getTotalElements());
        assertEquals(List.of("https://cdn.example/one.png"), result.getContent().get(0).imageUrls());
        assertEquals(List.of(), result.getContent().get(1).imageUrls());
        verify(mediaClient).imageUrls(List.of("product-1", "product-2"));
    }

    @Test
    void listMine_queriesOwnerAndKeepsNullImagesWhenMediaIsUnavailable() {
        var pageable = PageRequest.of(0, 20);
        var product = product("product-1", "seller-1");
        when(repository.findByUserId("seller-1", pageable)).thenReturn(new PageImpl<>(List.of(product), pageable, 1));
        when(mediaClient.imageUrls(List.of("product-1"))).thenReturn(null);

        var result = service.listMine("seller-1", pageable);

        assertNull(result.getContent().getFirst().imageUrls());
        verify(repository).findByUserId("seller-1", pageable);
    }

    @Test
    void get_returnsProductWithImages() {
        var product = product("product-1", "seller-1");
        when(repository.findById("product-1")).thenReturn(Optional.of(product));
        when(mediaClient.imageUrls(List.of("product-1"))).thenReturn(Map.of("product-1", List.of("image-url")));

        var result = service.get("product-1");

        assertEquals("product-1", result.id());
        assertEquals(List.of("image-url"), result.imageUrls());
    }

    @Test
    void get_throwsWhenProductDoesNotExist() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> service.get("missing"));
        verify(mediaClient, never()).imageUrls(any());
    }

    @Test
    void update_changesOwnedProductAndReturnsImages() {
        var product = product("product-1", "seller-1");
        var request = new ProductRequest("  Updated keyboard ", "New description", 129.99, 5L);
        when(repository.findById("product-1")).thenReturn(Optional.of(product));
        when(repository.save(product)).thenReturn(product);
        when(mediaClient.imageUrls(List.of("product-1"))).thenReturn(Map.of());

        var result = service.update("product-1", request, "seller-1");

        assertEquals("Updated keyboard", product.getName());
        assertEquals("New description", product.getDescription());
        assertEquals(129.99, product.getPrice());
        assertEquals(5L, product.getQuantity());
        assertEquals(List.of(), result.imageUrls());
        verify(repository).save(product);
    }

    @Test
    void update_throwsWhenProductBelongsToAnotherSeller() {
        var product = product("product-1", "seller-1");
        when(repository.findById("product-1")).thenReturn(Optional.of(product));

        assertThrows(ProductNotFoundException.class,
                () -> service.update("product-1", new ProductRequest("Keyboard", null, 1.0, 1L), "seller-2"));
        verify(repository, never()).save(any(Product.class));
    }

    @Test
    void delete_removesOwnedProductAndItsImages() {
        var product = product("product-1", "seller-1");
        when(repository.findById("product-1")).thenReturn(Optional.of(product));

        service.delete("product-1", "seller-1");

        verify(repository).delete(product);
        verify(mediaClient).deleteImagesOf("product-1", "seller-1");
    }

    @Test
    void ownerOf_returnsProductOwner() {
        when(repository.findById("product-1")).thenReturn(Optional.of(product("product-1", "seller-1")));

        assertEquals("seller-1", service.ownerOf("product-1"));
    }

    private static Product product(String id, String userId) {
        var product = new Product();
        product.setId(id);
        product.setName("Keyboard");
        product.setDescription("Mechanical keyboard");
        product.setPrice(99.99);
        product.setQuantity(3L);
        product.setUserId(userId);
        product.setCreatedAt(Instant.EPOCH);
        product.setUpdatedAt(Instant.EPOCH);
        return product;
    }
}
