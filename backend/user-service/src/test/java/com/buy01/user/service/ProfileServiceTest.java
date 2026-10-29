package com.buy01.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.buy01.user.exception.ResourceNotFoundException;
import com.buy01.user.model.Role;
import com.buy01.user.model.User;
import com.buy01.user.repository.UserRepository;
import com.buy01.user.services.ProfileService;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProfileService profileService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id("user-1")
                .name("Ahmed")
                .email("ahmed@example.com")
                .password("encoded-password")
                .role(Role.SELLER)
                .avatar("avatar-1")
                .build();
    }

    @Test
    void loadUserByUsername_returnsUserForKnownEmail() {
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        var result = profileService.loadUserByUsername(user.getEmail());

        assertSame(user, result);
        verify(userRepository).findByEmail(user.getEmail());
    }

    @Test
    void loadUserByUsername_throwsForUnknownEmail() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> profileService.loadUserByUsername("missing@example.com"));
        verify(userRepository).findByEmail("missing@example.com");
    }

    @Test
    void getProfile_returnsMappedProfileForKnownUser() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        var result = profileService.getProfile(user.getId());

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(user.getId(), result.getBody().id());
        assertEquals(user.getName(), result.getBody().name());
        assertEquals(user.getEmail(), result.getBody().email());
        assertEquals(user.getRole(), result.getBody().role());
        assertEquals(user.getAvatar(), result.getBody().avatar());
        verify(userRepository).findById(user.getId());
    }

    @Test
    void getProfile_throwsForUnknownUser() {
        when(userRepository.findById("missing-id")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> profileService.getProfile("missing-id"));
        verify(userRepository).findById("missing-id");
    }

    @Test
    void getProfileService_delegatesToProfileLookup() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        var result = profileService.getProfileService(user.getId());

        assertEquals(user.getId(), result.getBody().id());
        verify(userRepository).findById(user.getId());
    }
}
