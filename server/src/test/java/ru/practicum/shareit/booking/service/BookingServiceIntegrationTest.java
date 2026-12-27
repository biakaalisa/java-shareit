package ru.practicum.shareit.booking.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingServiceIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private EntityManager entityManager;

    private User owner;
    private User booker;
    private User anotherUser;
    private Item item;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        owner = createUser("Ivan", "ivan@example.com");
        booker = createUser("Alex", "alex@example.com");
        anotherUser = createUser("Max", "max@example.com");

        item = createItem(owner, "Drill", true);

        now = LocalDateTime.now().withNano(0);
    }

    @Test
    void createShouldPersistBookingWithWaitingStatus() {
        BookingRequestDto dto = createBookingRequestDto(
                item.getId(), now.plusDays(1), now.plusDays(2));

        BookingDto result = bookingService.create(
                booker.getId(), dto);

        flushAndClear();

        assertNotNull(result.getId());

        Booking savedBooking = bookingRepository
                .findById(result.getId())
                .orElseThrow();

        assertEquals(BookingStatus.WAITING,
                savedBooking.getStatus());
        assertEquals(booker.getId(),
                savedBooking.getBooker().getId());
        assertEquals(item.getId(),
                savedBooking.getItem().getId());
        assertEquals(dto.getStart(), savedBooking.getStart());
        assertEquals(dto.getEnd(), savedBooking.getEnd());

        assertEquals(BookingStatus.WAITING, result.getStatus());
        assertEquals(booker.getId(), result.getBooker().getId());
        assertEquals(item.getId(), result.getItem().getId());
        assertEquals("Alex", result.getBooker().getName());
        assertEquals("Drill", result.getItem().getName());
    }

    @Test
    void createShouldThrowWhenBookingOwnItem() {
        BookingRequestDto dto = createBookingRequestDto(
                item.getId(), now.plusDays(1), now.plusDays(2));

        flushAndClear();

        assertThrows(NotFoundException.class,
                () -> bookingService.create(owner.getId(), dto));
    }

    @Test
    void createShouldThrowWhenItemUnavailable() {
        Item unavailableItem = createItem(
                owner, "Hammer", false);

        BookingRequestDto dto = createBookingRequestDto(
                unavailableItem.getId(),
                now.plusDays(1),
                now.plusDays(2));

        flushAndClear();

        assertThrows(ValidationException.class,
                () -> bookingService.create(booker.getId(), dto));
    }

    @Test
    void createShouldThrowWhenItemNotFound() {
        BookingRequestDto dto = createBookingRequestDto(
                Long.MAX_VALUE,
                now.plusDays(1),
                now.plusDays(2));

        assertThrows(NotFoundException.class,
                () -> bookingService.create(booker.getId(), dto));
    }

    @Test
    void createShouldThrowWhenUserNotFound() {
        BookingRequestDto dto = createBookingRequestDto(
                item.getId(), now.plusDays(1), now.plusDays(2));

        assertThrows(NotFoundException.class,
                () -> bookingService.create(Long.MAX_VALUE, dto));
    }

    @ParameterizedTest
    @CsvSource({
            "true, APPROVED",
            "false, REJECTED"
    })
    void approveShouldPersistChangedStatus(
            boolean approved, BookingStatus expectedStatus) {

        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.WAITING);

        flushAndClear();

        BookingDto result = bookingService.approve(
                owner.getId(), booking.getId(), approved);

        flushAndClear();

        Booking updatedBooking = bookingRepository
                .findById(booking.getId())
                .orElseThrow();

        assertEquals(expectedStatus, updatedBooking.getStatus());
        assertEquals(expectedStatus, result.getStatus());
        assertEquals(booking.getId(), result.getId());
    }

    @ParameterizedTest
    @EnumSource(
            value = BookingStatus.class,
            names = {"APPROVED", "REJECTED", "CANCELED"}
    )
    void approveShouldThrowWhenBookingAlreadyProcessed(
            BookingStatus status) {

        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                status);

        flushAndClear();

        assertThrows(ValidationException.class,
                () -> bookingService.approve(
                        owner.getId(), booking.getId(), true));
    }

    @Test
    void approveShouldThrowWhenUserIsNotOwner() {
        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.WAITING);

        flushAndClear();

        assertThrows(ForbiddenException.class,
                () -> bookingService.approve(
                        anotherUser.getId(),
                        booking.getId(),
                        true));
    }

    @Test
    void approveShouldThrowWhenBookingNotFound() {
        assertThrows(NotFoundException.class,
                () -> bookingService.approve(
                        owner.getId(), Long.MAX_VALUE, true));
    }

    @Test
    void findByIdShouldReturnBookingForBooker() {
        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.WAITING);

        flushAndClear();

        BookingDto result = bookingService.findById(
                booker.getId(), booking.getId());

        assertEquals(booking.getId(), result.getId());
        assertEquals(booker.getId(), result.getBooker().getId());
        assertEquals(item.getId(), result.getItem().getId());
        assertEquals(BookingStatus.WAITING, result.getStatus());
        assertEquals(booking.getStart(), result.getStart());
        assertEquals(booking.getEnd(), result.getEnd());
    }

    @Test
    void findByIdShouldReturnBookingForOwner() {
        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.APPROVED);

        flushAndClear();

        BookingDto result = bookingService.findById(
                owner.getId(), booking.getId());

        assertEquals(booking.getId(), result.getId());
        assertEquals(booker.getId(), result.getBooker().getId());
        assertEquals(item.getId(), result.getItem().getId());
        assertEquals(BookingStatus.APPROVED, result.getStatus());
    }

    @Test
    void findByIdShouldThrowForAnotherUser() {
        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.APPROVED);

        flushAndClear();

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(
                        anotherUser.getId(), booking.getId()));
    }

    @Test
    void findByIdShouldThrowWhenBookingNotFound() {
        assertThrows(NotFoundException.class,
                () -> bookingService.findById(
                        booker.getId(), Long.MAX_VALUE));
    }

    @Test
    void findByIdShouldThrowWhenUserNotFound() {
        Booking booking = createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.APPROVED);

        flushAndClear();

        assertThrows(NotFoundException.class,
                () -> bookingService.findById(
                        Long.MAX_VALUE, booking.getId()));
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByBookerIdShouldFilterAndSortBookings(
            BookingState state) {

        BookingSet bookings = createBookingSet(item, booker);

        createBooking(
                item, anotherUser,
                now.plusDays(10), now.plusDays(11),
                BookingStatus.APPROVED);

        flushAndClear();

        List<BookingDto> result =
                bookingService.findAllByBookerId(
                        booker.getId(), state);

        assertEquals(
                expectedIds(state, bookings),
                result.stream().map(BookingDto::getId).toList());

        assertTrue(result.stream().allMatch(
                dto -> booker.getId().equals(
                        dto.getBooker().getId())));
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByOwnerIdShouldFilterAndSortBookings(
            BookingState state) {

        BookingSet bookings = createBookingSet(item, booker);

        Item anotherItem = createItem(
                anotherUser, "Hammer", true);

        createBooking(
                anotherItem, booker,
                now.plusDays(10), now.plusDays(11),
                BookingStatus.APPROVED);

        flushAndClear();

        List<BookingDto> result =
                bookingService.findAllByOwnerId(
                        owner.getId(), state);

        assertEquals(
                expectedIds(state, bookings),
                result.stream().map(BookingDto::getId).toList());

        assertTrue(result.stream().allMatch(
                dto -> item.getId().equals(
                        dto.getItem().getId())));
    }

    @Test
    void findAllByBookerIdShouldReturnEmptyList() {
        createBooking(
                item, anotherUser,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.APPROVED);

        flushAndClear();

        assertTrue(bookingService.findAllByBookerId(
                booker.getId(), BookingState.ALL).isEmpty());
    }

    @Test
    void findAllByOwnerIdShouldReturnEmptyList() {
        createBooking(
                item, booker,
                now.plusDays(1), now.plusDays(2),
                BookingStatus.APPROVED);

        flushAndClear();

        assertTrue(bookingService.findAllByOwnerId(
                anotherUser.getId(), BookingState.ALL).isEmpty());
    }

    @Test
    void findAllByBookerIdShouldThrowWhenUserNotFound() {
        assertThrows(NotFoundException.class,
                () -> bookingService.findAllByBookerId(
                        Long.MAX_VALUE, BookingState.ALL));
    }

    @Test
    void findAllByOwnerIdShouldThrowWhenUserNotFound() {
        assertThrows(NotFoundException.class,
                () -> bookingService.findAllByOwnerId(
                        Long.MAX_VALUE, BookingState.ALL));
    }

    private BookingSet createBookingSet(Item item, User booker) {
        Booking past = createBooking(
                item, booker,
                now.minusDays(10), now.minusDays(9),
                BookingStatus.APPROVED);

        Booking current = createBooking(
                item, booker,
                now.minusDays(1), now.plusDays(1),
                BookingStatus.APPROVED);

        Booking future = createBooking(
                item, booker,
                now.plusDays(2), now.plusDays(3),
                BookingStatus.APPROVED);

        Booking farFuture = createBooking(
                item, booker,
                now.plusDays(6), now.plusDays(7),
                BookingStatus.APPROVED);

        Booking waiting = createBooking(
                item, booker,
                now.plusDays(4), now.plusDays(5),
                BookingStatus.WAITING);

        Booking rejected = createBooking(
                item, booker,
                now.minusDays(4), now.minusDays(3),
                BookingStatus.REJECTED);

        return new BookingSet(
                past, current, future,
                farFuture, waiting, rejected);
    }

    private List<Long> expectedIds(
            BookingState state, BookingSet bookings) {

        return switch (state) {
            case ALL -> List.of(
                    bookings.farFuture().getId(),
                    bookings.waiting().getId(),
                    bookings.future().getId(),
                    bookings.current().getId(),
                    bookings.rejected().getId(),
                    bookings.past().getId());

            case CURRENT -> List.of(
                    bookings.current().getId());

            case PAST -> List.of(
                    bookings.rejected().getId(),
                    bookings.past().getId());

            case FUTURE -> List.of(
                    bookings.farFuture().getId(),
                    bookings.waiting().getId(),
                    bookings.future().getId());

            case WAITING -> List.of(
                    bookings.waiting().getId());

            case REJECTED -> List.of(
                    bookings.rejected().getId());
        };
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private Item createItem(
            User owner, String name, boolean available) {

        Item item = new Item();
        item.setName(name);
        item.setDescription("Description of " + name);
        item.setAvailable(available);
        item.setOwner(owner);
        return itemRepository.save(item);
    }

    private Booking createBooking(
            Item item, User booker,
            LocalDateTime start, LocalDateTime end,
            BookingStatus status) {

        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(start);
        booking.setEnd(end);
        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    private BookingRequestDto createBookingRequestDto(
            Long itemId, LocalDateTime start, LocalDateTime end) {

        BookingRequestDto dto = new BookingRequestDto();
        dto.setItemId(itemId);
        dto.setStart(start);
        dto.setEnd(end);
        return dto;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private record BookingSet(
            Booking past,
            Booking current,
            Booking future,
            Booking farFuture,
            Booking waiting,
            Booking rejected) {
    }
}