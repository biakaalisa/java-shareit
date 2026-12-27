package ru.practicum.shareit.request;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.client.BaseClient;
import ru.practicum.shareit.client.RestTemplateFactory;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;

@Service
public class ItemRequestClient extends BaseClient {
    private static final String API_PREFIX = "/requests";

    public ItemRequestClient(RestTemplateFactory factory) {
        super(factory.create(API_PREFIX));
    }

    public ResponseEntity<Object> create(
            Long userId, ItemRequestCreateDto requestDto) {
        return post("", userId, requestDto);
    }

    public ResponseEntity<Object> findAllByRequestorId(Long userId) {
        return get("", userId);
    }

    public ResponseEntity<Object> findAllByOtherRequestors(Long userId) {
        return get("/all", userId);
    }

    public ResponseEntity<Object> findById(
            Long userId, Long requestId) {
        return get("/" + requestId, userId);
    }
}