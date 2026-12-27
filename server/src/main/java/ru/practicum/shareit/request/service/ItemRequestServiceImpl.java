package ru.practicum.shareit.request.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestMapper;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemRequestServiceImpl implements ItemRequestService {

    private final ItemRequestRepository itemRequestRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final ItemRequestMapper itemRequestMapper;

    @Override
    @Transactional
    public ItemRequestDto create(Long userId, ItemRequestCreateDto dto) {
        User requestor = getUserOrThrow(userId);

        ItemRequest request = itemRequestMapper.toItemRequest(dto);
        request.setRequestor(requestor);
        request.setCreated(LocalDateTime.now());

        ItemRequest savedRequest = itemRequestRepository.save(request);

        return itemRequestMapper.toItemRequestDto(savedRequest, List.of());
    }

    @Override
    public List<ItemRequestDto> findAllByRequestorId(Long userId) {
        getUserOrThrow(userId);

        List<ItemRequest> requests = itemRequestRepository
                .findAllByRequestor_IdOrderByCreatedDesc(userId);

        return buildRequestDtos(requests);
    }

    @Override
    public List<ItemRequestDto> findAllByOtherRequestors(Long userId) {
        getUserOrThrow(userId);

        List<ItemRequest> requests = itemRequestRepository
                .findAllByRequestor_IdNotOrderByCreatedDesc(userId);

        return buildRequestDtos(requests);
    }

    @Override
    public ItemRequestDto findById(Long userId, Long requestId) {
        getUserOrThrow(userId);

        ItemRequest request = getRequestOrThrow(requestId);

        List<Item> items = itemRepository
                .findAllByRequest_IdOrderByIdAsc(requestId);

        return itemRequestMapper.toItemRequestDto(request, items);
    }

    private List<ItemRequestDto> buildRequestDtos(List<ItemRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }

        List<Long> requestIds = requests.stream()
                .map(ItemRequest::getId)
                .toList();

        List<Item> items = itemRepository
                .findAllByRequest_IdInOrderByIdAsc(requestIds);

        Map<Long, List<Item>> itemsByRequestId = items.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getRequest().getId()
                ));

        return requests.stream()
                .map(request -> itemRequestMapper.toItemRequestDto(
                        request,
                        itemsByRequestId.getOrDefault(
                                request.getId(), List.of()
                        )
                ))
                .toList();
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с ID " + userId + " не найден"
                ));
    }

    private ItemRequest getRequestOrThrow(Long requestId) {
        return itemRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException(
                        "Запрос с ID " + requestId + " не найден"
                ));
    }
}