package com.library.notification;

import com.library.wishlist.WishlistProjection;
import com.library.wishlist.WishlistRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService")
class NotificationServiceTest {

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @Mock
    private NotificationChannel notificationChannel;

    @InjectMocks
    private NotificationService notificationService;

    // ---- NOTIFY WISHLISTED USERS ----

    @Test
    @DisplayName("notifyWishlistedUsers - should notify all wishlisters")
    void notifyWishlistedUsers_success() {
        List<WishlistProjection> wishlisters = List.of(
                new WishlistProjection(1L, "user1@example.com", "user1"),
                new WishlistProjection(2L, "user2@example.com", "user2")
        );

        when(wishlistRepository.findWishlistersByBookId(1L)).thenReturn(wishlisters);
        when(notificationLogRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyWishlistedUsers(1L, "Clean Code");

        // Verify logs were saved
        verify(notificationLogRepository).saveAll(anyList());

        // Verify channel was called for each user
        verify(notificationChannel, times(2)).dispatch(anyLong(), anyString(), anyString());
        verify(notificationChannel).dispatch(eq(1L), eq("user1@example.com"), contains("Clean Code"));
        verify(notificationChannel).dispatch(eq(2L), eq("user2@example.com"), contains("Clean Code"));
    }

    @Test
    @DisplayName("notifyWishlistedUsers - should skip when no wishlisters")
    void notifyWishlistedUsers_noWishlisters() {
        when(wishlistRepository.findWishlistersByBookId(99L)).thenReturn(Collections.emptyList());

        notificationService.notifyWishlistedUsers(99L, "Unknown Book");

        verify(notificationLogRepository, never()).saveAll(any());
        verify(notificationChannel, never()).dispatch(any(), any(), any());
    }

    @Test
    @DisplayName("notifyWishlistedUsers - should create correct log entries")
    void notifyWishlistedUsers_createsLogs() {
        List<WishlistProjection> wishlisters = List.of(
                new WishlistProjection(1L, "user@example.com", "user")
        );

        when(wishlistRepository.findWishlistersByBookId(1L)).thenReturn(wishlisters);
        when(notificationLogRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyWishlistedUsers(1L, "Clean Code");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<NotificationLog>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationLogRepository).saveAll(captor.capture());

        List<NotificationLog> logs = captor.getValue();
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getUserId()).isEqualTo(1L);
        assertThat(logs.get(0).getBookId()).isEqualTo(1L);
        assertThat(logs.get(0).getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(logs.get(0).getMessage()).contains("Clean Code");
    }

    @Test
    @DisplayName("notifyWishlistedUsers - message format is correct")
    void notifyWishlistedUsers_messageFormat() {
        List<WishlistProjection> wishlisters = List.of(
                new WishlistProjection(42L, "test@example.com", "test")
        );

        when(wishlistRepository.findWishlistersByBookId(1L)).thenReturn(wishlisters);
        when(notificationLogRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        notificationService.notifyWishlistedUsers(1L, "Design Patterns");

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(notificationChannel).dispatch(eq(42L), any(), messageCaptor.capture());

        String message = messageCaptor.getValue();
        assertThat(message)
                .contains("user_id 42")
                .contains("Design Patterns")
                .contains("now available");
    }
}