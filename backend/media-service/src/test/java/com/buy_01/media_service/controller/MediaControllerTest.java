package com.buy_01.media_service.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.web.context.request.WebRequest;

import com.api.media_service.controller.MediaController;
import com.api.media_service.dto.MediaResponse;
import com.api.media_service.exception.InvalidMediaException;
import com.api.media_service.model.Media;
import com.api.media_service.service.MediaService;

@ExtendWith(MockitoExtension.class)
class MediaControllerTest {

    @Mock
    private MediaService service;

    @Mock
    private Authentication authentication;

    @Mock
    private WebRequest webRequest;

    @InjectMocks
    private MediaController controller;

    @Test
    void upload_delegatesFilesProductAndAuthenticatedUser() {
        var file = new MockMultipartFile("files", "image.jpg", "image/jpeg", new byte[] { 1, 2 });
        var expected = List.of(response("media-1", "product-1"));
        when(authentication.getName()).thenReturn("seller-1");
        when(service.uploadAll(List.of(file), "product-1", "seller-1")).thenReturn(expected);

        var result = controller.upload(List.of(file), "product-1", authentication);

        assertThat(result).isSameAs(expected);
        verify(service).uploadAll(List.of(file), "product-1", "seller-1");
    }

    @Test
    void get_returnsInlineCacheableImageResponse() {
        var media = media("media-1");
        var content = new ByteArrayInputStream(new byte[] { 1, 2, 3 });
        when(service.metadata("media-1")).thenReturn(media);
        when(webRequest.checkNotModified("\"media-1\"")).thenReturn(false);
        when(service.content(media)).thenReturn(content);

        var result = controller.get("media-1", webRequest);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getHeaders().getContentType().toString()).isEqualTo("image/jpeg");
        assertThat(result.getHeaders().getContentLength()).isEqualTo(3);
        assertThat(result.getHeaders().getETag()).isEqualTo("\"media-1\"");
        assertThat(result.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).isEqualTo("inline");
        assertThat(result.getBody()).isNotNull();
        verify(service).content(media);
    }

    @Test
    void get_returnsNullWhenImageHasNotChanged() {
        when(service.metadata("media-1")).thenReturn(media("media-1"));
        when(webRequest.checkNotModified("\"media-1\"")).thenReturn(true);

        assertThat(controller.get("media-1", webRequest)).isNull();
        verify(service).metadata("media-1");
    }

    @Test
    void byProducts_delegatesValidProductIds() {
        var ids = List.of("product-1", "product-2");
        var expected = Map.of("product-1", List.of("/media/images/media-1"), "product-2", List.<String>of());
        when(service.urlsByProduct(ids)).thenReturn(expected);

        assertThat(controller.byProducts(ids)).isSameAs(expected);
        verify(service).urlsByProduct(ids);
    }

    @Test
    void byProducts_rejectsMoreThanOneHundredProductIds() {
        var ids = java.util.stream.IntStream.range(0, 101).mapToObj(i -> "product-" + i).toList();

        assertThatThrownBy(() -> controller.byProducts(ids))
                .isInstanceOf(InvalidMediaException.class)
                .hasMessage("Too many product ids (max 100)");
    }

    @Test
    void deleteByProduct_delegatesProductAndAuthenticatedUser() {
        when(authentication.getName()).thenReturn("seller-1");

        controller.deleteByProduct("product-1", authentication);

        verify(service).deleteByProduct("product-1", "seller-1");
    }

    @Test
    void delete_delegatesMediaAndAuthenticatedUser() {
        when(authentication.getName()).thenReturn("seller-1");

        controller.delete("media-1", authentication);

        verify(service).delete("media-1", "seller-1");
    }

    private static MediaResponse response(String id, String productId) {
        return new MediaResponse(id, "/media/images/" + id, productId, "image/jpeg", 3, Instant.EPOCH);
    }

    private static Media media(String id) {
        var media = new Media();
        media.setId(id);
        media.setImagePath("media/" + id + ".jpg");
        media.setContentType("image/jpeg");
        media.setSize(3);
        return media;
    }
}
