package ru.practicum.shareit.booking.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
import ru.practicum.shareit.booking.BookingState;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    private static final Sort BOOKING_SORT =
            Sort.by(Sort.Direction.DESC, "start");

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private BookingMapper bookingMapper;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private User owner;
    private User booker;
    private User anotherUser;
    private Item item;
    private Booking booking;
    private BookingDto bookingDto;
    private BookingRequestDto bookingRequestDto;

    @BeforeEach
    void setUp() {
        owner = createUser(1L, "Ivan");
        booker = createUser(2L, "Alex");
        anotherUser = createUser(3L, "Max");

        item = new Item();
        item.setId(1L);
        item.setName("Дрель");
        item.setDescription("Электрическая дрель");
        item.setAvailable(true);
        item.setOwner(owner);

        LocalDateTime now = LocalDateTime.now();

        bookingRequestDto = new BookingRequestDto();
        bookingRequestDto.setItemId(1L);
        bookingRequestDto.setStart(now.plusDays(1));
        bookingRequestDto.setEnd(now.plusDays(2));

        booking = new Booking();
        booking.setId(1L);
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(bookingRequestDto.getStart());
        booking.setEnd(bookingRequestDto.getEnd());
        booking.setStatus(BookingStatus.WAITING);

        bookingDto = new BookingDto();
        bookingDto.setId(1L);
        bookingDto.setStart(booking.getStart());
        bookingDto.setEnd(booking.getEnd());
        bookingDto.setStatus(BookingStatus.WAITING);
    }

    @Test
    void createShouldCreateBookingWithWaitingStatus() {
        Booking newBooking = new Booking();
        newBooking.setStart(bookingRequestDto.getStart());
        newBooking.setEnd(bookingRequestDto.getEnd());

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
        when(bookingMapper.toBooking(bookingRequestDto))
                .thenReturn(newBooking);
        when(bookingRepository.save(newBooking))
                .thenAnswer(invocation -> {
                    Booking savedBooking = invocation.getArgument(0);
                    savedBooking.setId(1L);
                    return savedBooking;
                });
        when(bookingMapper.toBookingDto(newBooking))
                .thenReturn(bookingDto);

        BookingDto result =
                bookingService.create(2L, bookingRequestDto);

        assertSame(bookingDto, result);
        assertSame(item, newBooking.getItem());
        assertSame(booker, newBooking.getBooker());
        assertEquals(BookingStatus.WAITING, newBooking.getStatus());
        assertEquals(bookingRequestDto.getStart(), newBooking.getStart());
        assertEquals(bookingRequestDto.getEnd(), newBooking.getEnd());

        verify(bookingRepository).save(newBooking);
        verify(bookingMapper).toBookingDto(newBooking);
    }

    @Test
    void createShouldThrowWhenUserNotFound() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.create(2L, bookingRequestDto));

        verifyNoInteractions(itemRepository,
                bookingRepository, bookingMapper);
    }

    @Test
    void createShouldThrowWhenItemNotFound() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.create(2L, bookingRequestDto));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    @Test
    void createShouldThrowWhenBookingOwnItem() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        assertThrows(NotFoundException.class,
                () -> bookingService.create(1L, bookingRequestDto));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    @Test
    void createShouldThrowWhenItemUnavailable() {
        item.setAvailable(false);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        assertThrows(ValidationException.class,
                () -> bookingService.create(2L, bookingRequestDto));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    @Test
    void createShouldThrowWhenAvailabilityIsNull() {
        item.setAvailable(null);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        assertThrows(ValidationException.class,
                () -> bookingService.create(2L, bookingRequestDto));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    @ParameterizedTest
    @CsvSource({
            "true, APPROVED",
            "false, REJECTED"
    })
    void approveShouldChangeBookingStatus(
            boolean approved, BookingStatus expectedStatus) {

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));
        when(bookingMapper.toBookingDto(booking))
                .thenAnswer(invocation -> {
                    Booking updatedBooking = invocation.getArgument(0);
                    bookingDto.setStatus(updatedBooking.getStatus());
                    return bookingDto;
                });

        BookingDto result =
                bookingService.approve(1L, 1L, approved);

        assertSame(bookingDto, result);
        assertEquals(expectedStatus, booking.getStatus());
        assertEquals(expectedStatus, result.getStatus());

        verify(bookingRepository, never()).save(any(Booking.class));
        verify(bookingMapper).toBookingDto(booking);
    }

    @ParameterizedTest
    @EnumSource(
            value = BookingStatus.class,
            names = {"APPROVED", "REJECTED", "CANCELED"}
    )
    void approveShouldThrowWhenBookingAlreadyProcessed(
            BookingStatus status) {

        booking.setStatus(status);

        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        assertThrows(ValidationException.class,
                () -> bookingService.approve(1L, 1L, true));

        assertEquals(status, booking.getStatus());

        verifyNoInteractions(bookingMapper);
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void approveShouldThrowWhenUserIsNotOwner() {
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        assertThrows(ForbiddenException.class,
                () -> bookingService.approve(2L, 1L, true));

        assertEquals(BookingStatus.WAITING, booking.getStatus());

        verifyNoInteractions(bookingMapper);
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void approveShouldThrowWhenBookingNotFound() {
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.approve(1L, 1L, true));

        verifyNoInteractions(bookingMapper);
    }

    @Test
    void findByIdShouldReturnBookingForBooker() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));
        when(bookingMapper.toBookingDto(booking))
                .thenReturn(bookingDto);

        BookingDto result = bookingService.findById(2L, 1L);

        assertSame(bookingDto, result);

        verify(bookingMapper).toBookingDto(booking);
    }

    @Test
    void findByIdShouldReturnBookingForOwner() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));
        when(bookingMapper.toBookingDto(booking))
                .thenReturn(bookingDto);

        BookingDto result = bookingService.findById(1L, 1L);

        assertSame(bookingDto, result);

        verify(bookingMapper).toBookingDto(booking);
    }

    @Test
    void findByIdShouldThrowForAnotherUser() {
        when(userRepository.findById(3L))
                .thenReturn(Optional.of(anotherUser));
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.of(booking));

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(3L, 1L));

        verifyNoInteractions(bookingMapper);
    }

    @Test
    void findByIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(2L, 1L));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    @Test
    void findByIdShouldThrowWhenBookingNotFound() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(bookingRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(2L, 1L));

        verifyNoInteractions(bookingMapper);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByBookerIdShouldReturnBookingsForState(
            BookingState state) {

        List<Booking> bookings = List.of(booking);
        List<BookingDto> expected = List.of(bookingDto);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));

        mockBookerBookings(state, bookings);

        when(bookingMapper.toBookingDtoList(bookings))
                .thenReturn(expected);

        List<BookingDto> result =
                bookingService.findAllByBookerId(2L, state);

        assertEquals(expected, result);

        verify(bookingMapper).toBookingDtoList(bookings);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByOwnerIdShouldReturnBookingsForState(
            BookingState state) {

        List<Booking> bookings = List.of(booking);
        List<BookingDto> expected = List.of(bookingDto);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));

        mockOwnerBookings(state, bookings);

        when(bookingMapper.toBookingDtoList(bookings))
                .thenReturn(expected);

        List<BookingDto> result =
                bookingService.findAllByOwnerId(1L, state);

        assertEquals(expected, result);

        verify(bookingMapper).toBookingDtoList(bookings);
    }

    @Test
    void findAllByBookerIdShouldReturnEmptyList() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(bookingRepository.findAllByBooker_Id(2L, BOOKING_SORT))
                .thenReturn(List.of());
        when(bookingMapper.toBookingDtoList(List.of()))
                .thenReturn(List.of());

        assertTrue(bookingService
                .findAllByBookerId(2L, BookingState.ALL)
                .isEmpty());

        verify(bookingMapper).toBookingDtoList(List.of());
    }

    @Test
    void findAllByOwnerIdShouldReturnEmptyList() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(bookingRepository
                .findAllByItem_Owner_Id(1L, BOOKING_SORT))
                .thenReturn(List.of());
        when(bookingMapper.toBookingDtoList(List.of()))
                .thenReturn(List.of());

        assertTrue(bookingService
                .findAllByOwnerId(1L, BookingState.ALL)
                .isEmpty());

        verify(bookingMapper).toBookingDtoList(List.of());
    }

    @Test
    void findAllByBookerIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.findAllByBookerId(
                        2L, BookingState.ALL));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    @Test
    void findAllByOwnerIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bookingService.findAllByOwnerId(
                        1L, BookingState.ALL));

        verifyNoInteractions(bookingRepository, bookingMapper);
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@example.com");
        return user;
    }

    private void mockBookerBookings(
            BookingState state, List<Booking> bookings) {

        switch (state) {
            case ALL -> when(bookingRepository
                    .findAllByBooker_Id(2L, BOOKING_SORT))
                    .thenReturn(bookings);

            case CURRENT -> when(bookingRepository
                    .findAllByBooker_IdAndStartLessThanEqualAndEndGreaterThan(
                            eq(2L),
                            any(LocalDateTime.class),
                            any(LocalDateTime.class),
                            eq(BOOKING_SORT)))
                    .thenReturn(bookings);

            case PAST -> when(bookingRepository
                    .findAllByBooker_IdAndEndLessThanEqual(
                            eq(2L),
                            any(LocalDateTime.class),
                            eq(BOOKING_SORT)))
                    .thenReturn(bookings);

            case FUTURE -> when(bookingRepository
                    .findAllByBooker_IdAndStartGreaterThan(
                            eq(2L),
                            any(LocalDateTime.class),
                            eq(BOOKING_SORT)))
                    .thenReturn(bookings);

            case WAITING -> when(bookingRepository
                    .findAllByBooker_IdAndStatus(
                            2L, BookingStatus.WAITING, BOOKING_SORT))
                    .thenReturn(bookings);

            case REJECTED -> when(bookingRepository
                    .findAllByBooker_IdAndStatus(
                            2L, BookingStatus.REJECTED, BOOKING_SORT))
                    .thenReturn(bookings);
        }
    }

    private void mockOwnerBookings(
            BookingState state, List<Booking> bookings) {

        switch (state) {
            case ALL -> when(bookingRepository
                    .findAllByItem_Owner_Id(1L, BOOKING_SORT))
                    .thenReturn(bookings);

            case CURRENT -> when(bookingRepository
                    .findAllByItem_Owner_IdAndStartLessThanEqualAndEndGreaterThan(
                            eq(1L),
                            any(LocalDateTime.class),
                            any(LocalDateTime.class),
                            eq(BOOKING_SORT)))
                    .thenReturn(bookings);

            case PAST -> when(bookingRepository
                    .findAllByItem_Owner_IdAndEndLessThanEqual(
                            eq(1L),
                            any(LocalDateTime.class),
                            eq(BOOKING_SORT)))
                    .thenReturn(bookings);

            case FUTURE -> when(bookingRepository
                    .findAllByItem_Owner_IdAndStartGreaterThan(
                            eq(1L),
                            any(LocalDateTime.class),
                            eq(BOOKING_SORT)))
                    .thenReturn(bookings);

            case WAITING -> when(bookingRepository
                    .findAllByItem_Owner_IdAndStatus(
                            1L, BookingStatus.WAITING, BOOKING_SORT))
                    .thenReturn(bookings);

            case REJECTED -> when(bookingRepository
                    .findAllByItem_Owner_IdAndStatus(
                            1L, BookingStatus.REJECTED, BOOKING_SORT))
                    .thenReturn(bookings);
        }
    }
}