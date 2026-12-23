package ru.practicum.shareit.item.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.*;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.repository.CommentRepository;
import ru.practicum.shareit.exception.ValidationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final ItemMapper itemMapper;
    private final ItemRequestRepository itemRequestRepository;

    @Override
    @Transactional
    public ItemDto create(Long userId, ItemDto itemDto) {
        User owner = getUserOrThrow(userId);

        Item item = itemMapper.toItem(itemDto);
        item.setId(null);
        item.setOwner(owner);

        if (itemDto.getRequestId() != null) {
            ItemRequest request = getRequestOrThrow(itemDto.getRequestId());
            item.setRequest(request);
        }

        Item savedItem = itemRepository.save(item);

        return itemMapper.toItemDto(savedItem);
    }

    @Override
    @Transactional
    public ItemDto update(Long userId, Long itemId, ItemDto itemDto) {
        getUserOrThrow(userId);
        Item item = getItemOrThrow(itemId);

        if (!item.getOwner().getId().equals(userId)) {
            throw new NotFoundException(
                    "Пользователь не является владельцем вещи");
        }

        if (itemDto.getName() != null && !itemDto.getName().isBlank()) {
            item.setName(itemDto.getName());
        }

        if (itemDto.getDescription() != null
                && !itemDto.getDescription().isBlank()) {
            item.setDescription(itemDto.getDescription());
        }

        if (itemDto.getAvailable() != null) {
            item.setAvailable(itemDto.getAvailable());
        }

        return itemMapper.toItemDto(item);
    }

    @Override
    public ItemWithBookingsDto findById(Long userId, Long itemId) {
        Item item = getItemOrThrow(itemId);

        List<Comment> comments = commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(List.of(itemId));

        if (!item.getOwner().getId().equals(userId)) {
            return itemMapper.toItemWithBookingsDto(
                    item, null, null, comments);
        }

        List<Booking> bookings = bookingRepository
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        List.of(itemId), BookingStatus.APPROVED);

        return buildItemWithBookingsDto(
                item, bookings, comments, LocalDateTime.now());
    }

    @Override
    public List<ItemWithBookingsDto> findAllByOwnerId(Long userId) {
        getUserOrThrow(userId);

        List<Item> items = itemRepository
                .findAllByOwner_IdOrderByIdAsc(userId);

        if (items.isEmpty()) {
            return List.of();
        }

        List<Long> itemIds = items.stream()
                .map(Item::getId)
                .toList();

        List<Booking> bookings = bookingRepository
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        itemIds, BookingStatus.APPROVED);

        List<Comment> comments = commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(itemIds);

        Map<Long, List<Booking>> bookingsByItemId = bookings.stream()
                .collect(Collectors.groupingBy(
                        booking -> booking.getItem().getId()));

        Map<Long, List<Comment>> commentsByItemId = comments.stream()
                .collect(Collectors.groupingBy(
                        comment -> comment.getItem().getId()));

        LocalDateTime now = LocalDateTime.now();

        return items.stream()
                .map(item -> buildItemWithBookingsDto(
                        item,
                        bookingsByItemId.getOrDefault(
                                item.getId(), List.of()),
                        commentsByItemId.getOrDefault(
                                item.getId(), List.of()),
                        now))
                .toList();
    }

    @Override
    public List<ItemDto> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        return itemMapper.toItemDtoList(itemRepository.search(text));
    }

    @Override
    public List<ItemDto> findAll() {
        return itemMapper.toItemDtoList(itemRepository.findAll());
    }

    @Override
    @Transactional
    public CommentDto createComment(
            Long userId, Long itemId, CommentRequestDto commentDto) {

        User author = getUserOrThrow(userId);
        Item item = getItemOrThrow(itemId);

        LocalDateTime now = LocalDateTime.now();

        boolean hasCompletedBooking = bookingRepository
                .existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
                        userId,
                        itemId,
                        BookingStatus.APPROVED,
                        now);

        if (!hasCompletedBooking) {
            throw new ValidationException(
                    "Пользователь не завершил аренду данной вещи");
        }

        Comment comment = commentMapper.toComment(commentDto);

        comment.setAuthor(author);
        comment.setItem(item);
        comment.setCreated(now);

        return commentMapper.toCommentDto(
                commentRepository.save(comment));
    }

    private ItemWithBookingsDto buildItemWithBookingsDto(
            Item item,
            List<Booking> bookings,
            List<Comment> comments,
            LocalDateTime now) {

        Booking lastBooking = null;
        Booking nextBooking = null;

        for (Booking booking : bookings) {
            if (!booking.getStart().isAfter(now)) {
                lastBooking = booking;
            } else {
                nextBooking = booking;
                break;
            }
        }

        return itemMapper.toItemWithBookingsDto(
                item, lastBooking, nextBooking, comments);
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с ID " + userId + " не найден"));
    }

    private Item getItemOrThrow(Long itemId) {
        return itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException(
                        "Вещь с ID " + itemId + " не найдена"));
    }

    private ItemRequest getRequestOrThrow(Long requestId) {
        return itemRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException(
                        "Запрос с ID " + requestId + " не найден"
                ));
    }
}
