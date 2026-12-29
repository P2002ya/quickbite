package com.quickbite.service;

import com.quickbite.dto.order.OrderStatusChangedEvent;
import com.quickbite.entity.Order;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.OrderRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.context.event.EventListener;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Secure customer SSE registry with current-status initial recovery.
 */
@Service
public class OrderEventService {

    private static final long SSE_TIMEOUT_MS = 30 * 60 * 1000L;

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> emitters =
            new ConcurrentHashMap<>();

    public OrderEventService(OrderRepository orderRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    public SseEmitter subscribe(String customerEmail, Long orderId) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException("Order ID must be a positive number");
        }
        User customer = findActiveCustomer(customerEmail);
        Order order = orderRepository.findByIdAndUser_Id(orderId, customer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        CopyOnWriteArrayList<SseEmitter> orderEmitters =
                emitters.computeIfAbsent(orderId, id -> new CopyOnWriteArrayList<>());
        orderEmitters.add(emitter);

        Runnable cleanup = () -> remove(orderId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());

        send(emitter, order.getId(), order.getStatus().name(),
                order.getUpdatedAt().toString(), "INITIAL");
        return emitter;
    }

    @EventListener
    public void onStatusChanged(OrderStatusChangedEvent event) {
        List<SseEmitter> orderEmitters = emitters.get(event.orderId());
        if (orderEmitters == null) {
            return;
        }
        for (SseEmitter emitter : orderEmitters) {
            send(emitter, event.orderId(), event.status().name(),
                    event.updatedAt().toString(), event.action(), event.eventId());
        }
    }

    private void send(SseEmitter emitter, Long orderId, String status,
                      String updatedAt, String action) {
        send(emitter, orderId, status, updatedAt, action, UUID.randomUUID().toString());
    }

    private void send(SseEmitter emitter, Long orderId, String status,
                      String updatedAt, String action, String eventId) {
        try {
            emitter.send(SseEmitter.event()
                    .id(eventId)
                    .name("order-status")
                    .data(new OrderStatusPayload(eventId, orderId, status, updatedAt, action)));
        } catch (IOException | IllegalStateException ignored) {
            remove(orderId, emitter);
        }
    }

    private void remove(Long orderId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> orderEmitters = emitters.get(orderId);
        if (orderEmitters == null) {
            return;
        }
        orderEmitters.remove(emitter);
        if (orderEmitters.isEmpty()) {
            emitters.remove(orderId, orderEmitters);
        }
    }

    private User findActiveCustomer(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    public record OrderStatusPayload(
            String eventId,
            Long orderId,
            String status,
            String updatedAt,
            String action
    ) {
    }
}
