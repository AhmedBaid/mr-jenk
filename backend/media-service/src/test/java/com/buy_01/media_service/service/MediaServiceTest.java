package com.buy_01.media_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.api.media_service.client.ProductClient;
import com.api.media_service.dto.MediaResponse;
import com.api.media_service.exception.InvalidMediaException;
import com.api.media_service.exception.MediaNotFoundException;
import com.api.media_service.model.Media;
import com.api.media_service.repository.MediaRepository;
import com.api.media_service.service.MediaService;
import com.api.media_service.storage.StorageService;

@ExtendWith(MockitoExtension.class)
class MediaServiceTest {

    @Mock
    private MediaRepository repo;

    @Mock
    private StorageService storage;

    @Mock
    private ProductClient productClient;

    @InjectMocks
    private MediaService mediaService;

    private byte[] validJpegBytes;

    @BeforeEach
    void setUp() {
        validJpegBytes = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01, 0x02 };
    }

    @Test
    void uploadAll_Success() {
        MockMultipartFile file = new MockMultipartFile(
                "files", "test.jpg", "image/jpeg", validJpegBytes);

        when(repo.save(any(Media.class))).thenAnswer(invocation -> {
            Media m = invocation.getArgument(0);
            m.setId("media-id-123");
            return m;
        });

        List<MediaResponse> responses = mediaService.uploadAll(List.of(file), "prod-1", "user-1");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).id()).isEqualTo("media-id-123");
        verify(productClient).assertOwnedBy("prod-1", "user-1");
        verify(storage).save(anyString(), any(), anyLong(), eq("image/jpeg"));
        verify(repo).save(any(Media.class));
    }

    @Test
    void uploadAll_ThrowsException_WhenFilesAreEmpty() {
        assertThatThrownBy(() -> mediaService.uploadAll(List.of(), "prod-1", "user-1"))
                .isInstanceOf(InvalidMediaException.class)
                .hasMessageContaining("At least one file is required");
    }

    @Test
    void uploadAll_ThrowsException_WhenTooManyFiles() {
        List<MultipartFile> files = List.of(
                new MockMultipartFile("files", "1.jpg", "image/jpeg", validJpegBytes),
                new MockMultipartFile("files", "2.jpg", "image/jpeg", validJpegBytes),
                new MockMultipartFile("files", "3.jpg", "image/jpeg", validJpegBytes),
                new MockMultipartFile("files", "4.jpg", "image/jpeg", validJpegBytes),
                new MockMultipartFile("files", "5.jpg", "image/jpeg", validJpegBytes),
                new MockMultipartFile("files", "6.jpg", "image/jpeg", validJpegBytes)
        );

        assertThatThrownBy(() -> mediaService.uploadAll(files, "prod-1", "user-1"))
                .isInstanceOf(InvalidMediaException.class)
                .hasMessageContaining("Too many files");
    }

    @Test
    void uploadAll_ThrowsException_WhenUnsupportedFileContent() {
        byte[] fakeBytes = new byte[] { 0x00, 0x01, 0x02, 0x03 };
        MockMultipartFile file = new MockMultipartFile(
                "files", "test.txt", "image/jpeg", fakeBytes);

        assertThatThrownBy(() -> mediaService.uploadAll(List.of(file), "prod-1", "user-1"))
                .isInstanceOf(InvalidMediaException.class)
                .hasMessageContaining("Unsupported image content");
    }

    @Test
    void delete_Success_WhenOwnerMatches() {
        Media media = new Media();
        media.setId("m-1");
        media.setImagePath("path/to/image.jpg");
        media.setOwnerId("user-1");

        when(repo.findById("m-1")).thenReturn(Optional.of(media));

        mediaService.delete("m-1", "user-1");

        verify(repo).delete(media);
        verify(storage).delete("path/to/image.jpg");
    }

    @Test
    void delete_ThrowsNotFound_WhenOwnerMismatch() {
        Media media = new Media();
        media.setId("m-1");
        media.setOwnerId("user-other");

        when(repo.findById("m-1")).thenReturn(Optional.of(media));

        assertThatThrownBy(() -> mediaService.delete("m-1", "user-1"))
                .isInstanceOf(MediaNotFoundException.class);

        verify(repo, never()).delete(any());
        verify(storage, never()).delete(any());
    }
}
