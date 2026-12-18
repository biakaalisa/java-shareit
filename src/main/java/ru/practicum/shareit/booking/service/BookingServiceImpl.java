package ru.practicum.shareit.booking.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
import ru.practicum.shareit.booking.BookingState;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;
import ru.practicum.shareit.exception.ForbiddenException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {

    private static final Sort BOOKING_SORT =
            Sort.by(Sort.Direction.DESC, "start");

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final BookingMapper bookingMapper;

    @Override
    @Transactional
    public BookingDto create(Long userId, BookingRequestDto bookingDto) {
        User booker = getUserOrThrow(userId);
        Item item = getItemOrThrow(bookingDto.getItemId());

        validateBookingDates(bookingDto);

        if (item.getOwner().getId().equals(userId)) {
            throw new NotFoundException(
                    "Нельзя забронировать собственную вещь");
        }

        if (!Boolean.TRUE.equals(item.getAvailable())) {
            throw new ValidationException(
                    "Вещь недоступна для бронирования");
        }

        Booking booking = bookingMapper.toBooking(bookingDto);

        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStatus(BookingStatus.WAITING);

        return bookingMapper.toBookingDto(
                bookingRepository.save(booking));
    }

    @Override
    @Transactional
    public BookingDto approve(Long userId, Long bookingId, boolean approved) {
        Booking booking = getBookingOrThrow(bookingId);

        if (!booking.getItem().getOwner().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Пользователь не является владельцем вещи");
        }

        if (booking.getStatus() != BookingStatus.WAITING) {
            throw new ValidationException(
                    "Бронирование уже обработано");
        }

        booking.setStatus(approved
                ? BookingStatus.APPROVED
                : BookingStatus.REJECTED);

        return bookingMapper.toBookingDto(booking);
    }

    @Override
    public BookingDto findById(Long userId, Long bookingId) {
        getUserOrThrow(userId);
        Booking booking = getBookingOrThrow(bookingId);

        boolean isBooker = booking.getBooker().getId().equals(userId);
        boolean isOwner = booking.getItem().getOwner().getId().equals(userId);

        if (!isBooker && !isOwner) {
            throw new NotFoundException(
                    "Бронирование недоступно пользователю");
        }

        return bookingMapper.toBookingDto(booking);
    }

    @Override
    public List<BookingDto> findAllByBookerId(Long userId, BookingState state) {
        getUserOrThrow(userId);
        LocalDateTime now = LocalDateTime.now();

        List<Booking> bookings = switch (state) {
            case ALL -> bookingRepository
                    .findAllByBooker_Id(userId, BOOKING_SORT);

            case CURRENT -> bookingRepository
                    .findAllByBooker_IdAndStartLessThanEqualAndEndGreaterThan(
                            userId, now, now, BOOKING_SORT);

            case PAST -> bookingRepository
                    .findAllByBooker_IdAndEndLessThanEqual(
                            userId, now, BOOKING_SORT);

            case FUTURE -> bookingRepository
                    .findAllByBooker_IdAndStartGreaterThan(
                            userId, now, BOOKING_SORT);

            case WAITING -> bookingRepository
                    .findAllByBooker_IdAndStatus(
                            userId, BookingStatus.WAITING, BOOKING_SORT);

            case REJECTED -> bookingRepository
                    .findAllByBooker_IdAndStatus(
                            userId, BookingStatus.REJECTED, BOOKING_SORT);
        };

        return bookingMapper.toBookingDtoList(bookings);
    }

    @Override
    public List<BookingDto> findAllByOwnerId(Long userId, BookingState state) {
        getUserOrThrow(userId);
        LocalDateTime now = LocalDateTime.now();

        List<Booking> bookings = switch (state) {
            case ALL -> bookingRepository
                    .findAllByItem_Owner_Id(userId, BOOKING_SORT);

            case CURRENT -> bookingRepository
                    .findAllByItem_Owner_IdAndStartLessThanEqualAndEndGreaterThan(
                            userId, now, now, BOOKING_SORT);

            case PAST -> bookingRepository
                    .findAllByItem_Owner_IdAndEndLessThanEqual(
                            userId, now, BOOKING_SORT);

            case FUTURE -> bookingRepository
                    .findAllByItem_Owner_IdAndStartGreaterThan(
                            userId, now, BOOKING_SORT);

            case WAITING -> bookingRepository
                    .findAllByItem_Owner_IdAndStatus(
                            userId, BookingStatus.WAITING, BOOKING_SORT);

            case REJECTED -> bookingRepository
                    .findAllByItem_Owner_IdAndStatus(
                            userId, BookingStatus.REJECTED, BOOKING_SORT);
        };

        return bookingMapper.toBookingDtoList(bookings);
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

    private Booking getBookingOrThrow(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException(
                        "Бронирование с ID " + bookingId + " не найдено"));
    }

    private void validateBookingDates(BookingRequestDto dto) {
        LocalDateTime start = dto.getStart();
        LocalDateTime end = dto.getEnd();
        LocalDateTime now = LocalDateTime.now();

        if (start == null || end == null) {
            throw new ValidationException(
                    "Необходимо указать даты бронирования");
        }

        if (!start.isAfter(now)) {
            throw new ValidationException(
                    "Дата начала должна находиться в будущем");
        }

        if (!end.isAfter(start)) {
            throw new ValidationException(
                    "Дата окончания должна быть позже даты начала");
        }
    }
}
