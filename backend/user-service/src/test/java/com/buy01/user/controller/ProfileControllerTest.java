package com.buy01.user.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.mock.web.MockMultipartFile;

import com.buy01.user.DTO.MediaResponse;
import com.buy01.user.DTO.ProfileDTO.ProfileResponse;
import com.buy01.user.client.MediaService;
import com.buy01.user.model.Role;
import com.buy01.user.model.User;
import com.buy01.user.repository.UserRepository;
import com.buy01.user.services.ProfileService;

@ExtendWith(MockitoExtension.class)
class ProfileControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProfileService profileService;

    @Mock
    private MediaService mediaService;

    @Mock
    private Principal principal;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ProfileController profileController;

    @Test
    void getUser_returnsProfileForAuthenticatedPrincipal() {
        ProfileResponse profile = new ProfileResponse("user-1", "Ahmed", "ahmed@example.com", Role.CLIENT, "avatar-1");
        when(principal.getName()).thenReturn("user-1");
        when(profileService.getProfile("user-1")).thenReturn(org.springframework.http.ResponseEntity.ok(profile));

        var result = profileController.getUser(principal);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(profile, result.getBody());
        verify(profileService).getProfile("user-1");
    }

    @Test
    void updateAvatar_storesMediaIdAndReturnsIt() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[] { 1, 2 });
        User user = User.builder().id("user-1").email("ahmed@example.com").role(Role.SELLER).build();
        MediaResponse media = new MediaResponse("media-1", "url", null, "image/png", 2, Instant.now());
        when(mediaService.upload(anyList(), isNull())).thenReturn(List.of(media));
        when(authentication.getName()).thenReturn("user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));

        var result = profileController.updateAvatar(file, authentication);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(Map.of("MediaId", "media-1"), result.getBody());
        assertEquals("media-1", user.getAvatar());
        verify(userRepository).save(user);
    }

    @Test
    void updateAvatar_returnsServerErrorWhenMediaServiceReturnsNoFiles() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[] { 1, 2 });
        when(mediaService.upload(anyList(), isNull())).thenReturn(List.of());

        var result = profileController.updateAvatar(file, authentication);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, result.getStatusCode());
        assertEquals(Map.of("error", "Invalid response from media service"), result.getBody());
        verify(userRepository, never()).findById(org.mockito.ArgumentMatchers.anyString());
        verify(userRepository, never()).save(org.mockito.ArgumentMatchers.any(User.class));
    }
}
