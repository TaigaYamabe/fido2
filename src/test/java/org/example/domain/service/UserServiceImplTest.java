package org.example.domain.service;

import org.example.domain.model.User;
import org.example.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserServiceImpl}.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        // default: no duplicates
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.insert(any(User.class))).thenReturn(1L);
    }

    @Test
    void register_success() {
        User user = userService.register("alice", "alice@example.com");

        assertNotNull(user);
        assertEquals(1L, user.getId());
        assertEquals("alice", user.getUsername());
        assertEquals("alice@example.com", user.getEmail());
        verify(userRepository).insert(any(User.class));
    }

    @Test
    void register_duplicateUsername_throws() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> userService.register("alice", "other@example.com"));
        verify(userRepository, never()).insert(any());
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> userService.register("bob", "alice@example.com"));
        verify(userRepository, never()).insert(any());
    }

    @Test
    void findByUsername_found() {
        User u = new User();
        u.setId(42L);
        u.setUsername("alice");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(u));

        User found = userService.findByUsername("alice");
        assertNotNull(found);
        assertEquals(42L, found.getId());
    }

    @Test
    void findByUsername_notFound_returnsNull() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());
        assertNull(userService.findByUsername("nobody"));
    }
}
