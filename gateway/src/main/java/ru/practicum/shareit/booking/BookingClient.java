package ru.practicum.shareit.booking;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.client.BaseClient;
import ru.practicum.shareit.client.RestTemplateFactory;

import java.util.Map;

@Service
public class BookingClient extends BaseClient {
    private static final String API_PREFIX = "/bookings";

    public BookingClient(RestTemplateFactory factory) {
        super(factory.create(API_PREFIX));
    }

    public ResponseEntity<Object> create(
            Long userId, BookingRequestDto bookingDto) {
        return post("", userId, bookingDto);
    }

    public ResponseEntity<Object> approve(
            Long userId, Long bookingId, boolean approved) {
        Map<String, Object> parameters = Map.of(
                "bookingId", bookingId,
                "approved", approved
        );

        return patch("/{bookingId}?approved={approved}",
                userId, parameters, null);
    }

    public ResponseEntity<Object> findById(
            Long userId, Long bookingId) {
        return get("/" + bookingId, userId);
    }

    public ResponseEntity<Object> findAllByBookerId(
            Long userId, BookingState state) {
        Map<String, Object> parameters = Map.of(
                "state", state.name()
        );

        return get("?state={state}", userId, parameters);
    }

    public ResponseEntity<Object> findAllByOwnerId(
            Long userId, BookingState state) {
        Map<String, Object> parameters = Map.of(
                "state", state.name()
        );

        return get("/owner?state={state}", userId, parameters);
    }
}