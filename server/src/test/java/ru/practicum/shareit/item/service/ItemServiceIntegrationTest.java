package ru.practicum.shareit.item.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.Comment;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.item.repository.CommentRepository;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItemServiceIntegrationTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private ItemRequestRepository itemRequestRepository;

    @Autowired
    private EntityManager entityManager;

    private User owner;
    private User booker;
    private User anotherUser;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        owner = createUser("Ivan", "ivan@example.com");
        booker = createUser("Alex", "alex@example.com");
        anotherUser = createUser("Max", "max@example.com");

        now = LocalDateTime.now().withNano(0);
    }

    @Test
    void createShouldSaveItemWithOwner() {
        ItemDto dto = createItemDto(
                "Drill", "Electric tool", true);

        ItemDto result = itemService.create(owner.getId(), dto);

        flushAndClear();

        assertNotNull(result.getId());

        Item savedItem = itemRepository.findById(result.getId())
                .orElseThrow();

        assertEquals("Drill", savedItem.getName());
        assertEquals("Electric tool", savedItem.getDescription());
        assertTrue(savedItem.getAvailable());
        assertEquals(owner.getId(), savedItem.getOwner().getId());
        assertNull(savedItem.getRequest());
        assertNull(result.getRequestId());
    }

    @Test
    void createShouldSaveItemWithRequest() {
        ItemRequest request = new ItemRequest();
        request.setDescription("Need a drill");
        request.setRequestor(booker);
        request.setCreated(now);

        request = itemRequestRepository.save(request);

        ItemDto dto = createItemDto(
                "Drill", "Electric tool", true);
        dto.setRequestId(request.getId());

        ItemDto result = itemService.create(owner.getId(), dto);

        flushAndClear();

        Item savedItem = itemRepository.findById(result.getId())
                .orElseThrow();

        assertNotNull(savedItem.getRequest());
        assertEquals(request.getId(),
                savedItem.getRequest().getId());
        assertEquals(request.getId(), result.getRequestId());
        assertEquals(owner.getId(), savedItem.getOwner().getId());
    }

    @Test
    void updateShouldPersistChangedFields() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        flushAndClear();

        ItemDto updateDto = createItemDto(
                "New drill", "New description", false);

        ItemDto result = itemService.update(
                owner.getId(), item.getId(), updateDto);

        flushAndClear();

        Item updatedItem = itemRepository.findById(item.getId())
                .orElseThrow();

        assertEquals("New drill", updatedItem.getName());
        assertEquals("New description", updatedItem.getDescription());
        assertFalse(updatedItem.getAvailable());
        assertEquals(owner.getId(), updatedItem.getOwner().getId());

        assertEquals("New drill", result.getName());
        assertEquals("New description", result.getDescription());
        assertFalse(result.getAvailable());
    }

    @Test
    void updateShouldPersistOnlyProvidedFields() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        flushAndClear();

        ItemDto updateDto = new ItemDto();
        updateDto.setAvailable(false);

        itemService.update(owner.getId(), item.getId(), updateDto);

        flushAndClear();

        Item updatedItem = itemRepository.findById(item.getId())
                .orElseThrow();

        assertEquals("Drill", updatedItem.getName());
        assertEquals("Electric tool", updatedItem.getDescription());
        assertFalse(updatedItem.getAvailable());
    }

    @Test
    void updateShouldThrowWhenUserIsNotOwner() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        flushAndClear();

        ItemDto updateDto = new ItemDto();
        updateDto.setName("Changed name");

        assertThrows(NotFoundException.class,
                () -> itemService.update(
                        anotherUser.getId(),
                        item.getId(),
                        updateDto));
    }

    @Test
    void findByIdShouldReturnPersistedItem() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        flushAndClear();

        ItemWithBookingsDto result = itemService.findById(
                owner.getId(), item.getId());

        assertEquals(item.getId(), result.getId());
        assertEquals("Drill", result.getName());
        assertEquals("Electric tool", result.getDescription());
        assertTrue(result.getAvailable());
        assertNull(result.getLastBooking());
        assertNull(result.getNextBooking());
        assertTrue(result.getComments().isEmpty());
    }

    @Test
    void findByIdShouldReturnLastAndNextApprovedBookings() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        createBooking(item, booker,
                now.minusDays(10), now.minusDays(9),
                BookingStatus.APPROVED);

        Booking lastBooking = createBooking(item, booker,
                now.minusDays(3), now.minusDays(2),
                BookingStatus.APPROVED);

        Booking nextBooking = createBooking(item, booker,
                now.plusDays(2), now.plusDays(3),
                BookingStatus.APPROVED);

        createBooking(item, booker,
                now.plusDays(5), now.plusDays(6),
                BookingStatus.APPROVED);

        createBooking(item, booker,
                now.minusDays(1), now.minusHours(1),
                BookingStatus.REJECTED);

        createBooking(item, booker,
                now.plusHours(1), now.plusHours(2),
                BookingStatus.WAITING);

        flushAndClear();

        ItemWithBookingsDto result = itemService.findById(
                owner.getId(), item.getId());

        assertNotNull(result.getLastBooking());
        assertNotNull(result.getNextBooking());

        assertEquals(lastBooking.getId(),
                result.getLastBooking().getId());
        assertEquals(nextBooking.getId(),
                result.getNextBooking().getId());

        assertEquals(booker.getId(),
                result.getLastBooking().getBookerId());
        assertEquals(booker.getId(),
                result.getNextBooking().getBookerId());
    }

    @Test
    void findByIdShouldHideBookingsFromNonOwner() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        createBooking(item, booker,
                now.minusDays(3), now.minusDays(2),
                BookingStatus.APPROVED);

        createBooking(item, booker,
                now.plusDays(2), now.plusDays(3),
                BookingStatus.APPROVED);

        Comment comment = createComment(
                item, booker, "Great tool", now.minusHours(1));

        flushAndClear();

        ItemWithBookingsDto result = itemService.findById(
                anotherUser.getId(), item.getId());

        assertNull(result.getLastBooking());
        assertNull(result.getNextBooking());

        assertEquals(1, result.getComments().size());
        assertEquals(comment.getId(),
                result.getComments().getFirst().getId());
        assertEquals("Great tool",
                result.getComments().getFirst().getText());
        assertEquals("Alex",
                result.getComments().getFirst().getAuthorName());
    }

    @Test
    void findAllByOwnerIdShouldReturnOnlyOwnerItems() {
        Item firstItem = createItem(
                owner, "Drill", "Electric tool", true);

        Item secondItem = createItem(
                owner, "Hammer", "Hand tool", false);

        createItem(
                anotherUser, "Saw", "Cutting tool", true);

        flushAndClear();

        List<ItemWithBookingsDto> result =
                itemService.findAllByOwnerId(owner.getId());

        assertEquals(2, result.size());

        assertEquals(
                List.of(firstItem.getId(), secondItem.getId()),
                result.stream().map(ItemDto::getId).toList());
    }

    @Test
    void findAllByOwnerIdShouldGroupBookingsAndComments() {
        Item firstItem = createItem(
                owner, "Drill", "Electric tool", true);

        Item secondItem = createItem(
                owner, "Hammer", "Hand tool", true);

        Item thirdItem = createItem(
                owner, "Saw", "Cutting tool", true);

        Booking lastBooking = createBooking(firstItem, booker,
                now.minusDays(3), now.minusDays(2),
                BookingStatus.APPROVED);

        Booking nextBooking = createBooking(secondItem, booker,
                now.plusDays(2), now.plusDays(3),
                BookingStatus.APPROVED);

        Comment firstComment = createComment(
                firstItem, booker, "First comment",
                now.minusHours(2));

        Comment secondComment = createComment(
                firstItem, anotherUser, "Second comment",
                now.minusHours(1));

        Comment thirdComment = createComment(
                secondItem, booker, "Third comment",
                now);

        flushAndClear();

        List<ItemWithBookingsDto> result =
                itemService.findAllByOwnerId(owner.getId());

        assertEquals(3, result.size());

        ItemWithBookingsDto first = result.get(0);
        ItemWithBookingsDto second = result.get(1);
        ItemWithBookingsDto third = result.get(2);

        assertEquals(firstItem.getId(), first.getId());
        assertEquals(lastBooking.getId(),
                first.getLastBooking().getId());
        assertNull(first.getNextBooking());
        assertEquals(2, first.getComments().size());

        assertEquals(
                List.of(firstComment.getId(), secondComment.getId()),
                first.getComments().stream()
                        .map(CommentDto::getId)
                        .toList());

        assertEquals(secondItem.getId(), second.getId());
        assertNull(second.getLastBooking());
        assertEquals(nextBooking.getId(),
                second.getNextBooking().getId());
        assertEquals(1, second.getComments().size());
        assertEquals(thirdComment.getId(),
                second.getComments().getFirst().getId());

        assertEquals(thirdItem.getId(), third.getId());
        assertNull(third.getLastBooking());
        assertNull(third.getNextBooking());
        assertTrue(third.getComments().isEmpty());
    }

    @Test
    void findAllByOwnerIdShouldReturnEmptyList() {
        assertTrue(itemService
                .findAllByOwnerId(owner.getId())
                .isEmpty());
    }

    @Test
    void searchShouldFindItemByName() {
        Item item = createItem(
                owner, "Electric drill", "Tool", true);

        createItem(owner, "Hammer", "Hand tool", true);

        flushAndClear();

        List<ItemDto> result = itemService.search("drill");

        assertEquals(1, result.size());
        assertEquals(item.getId(), result.getFirst().getId());
    }

    @Test
    void searchShouldFindItemByDescription() {
        Item item = createItem(
                owner, "Tool", "Electric drill", true);

        createItem(owner, "Hammer", "Hand tool", true);

        flushAndClear();

        List<ItemDto> result = itemService.search("drill");

        assertEquals(1, result.size());
        assertEquals(item.getId(), result.getFirst().getId());
    }

    @Test
    void searchShouldIgnoreCase() {
        Item item = createItem(
                owner, "Electric DRILL", "Tool", true);

        flushAndClear();

        List<ItemDto> result = itemService.search("dRiLl");

        assertEquals(1, result.size());
        assertEquals(item.getId(), result.getFirst().getId());
    }

    @Test
    void searchShouldExcludeUnavailableItems() {
        Item availableItem = createItem(
                owner, "Drill", "Electric tool", true);

        createItem(
                anotherUser, "Drill", "Electric tool", false);

        flushAndClear();

        List<ItemDto> result = itemService.search("drill");

        assertEquals(1, result.size());
        assertEquals(availableItem.getId(),
                result.getFirst().getId());
        assertTrue(result.getFirst().getAvailable());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void searchShouldReturnEmptyListForBlankText(String text) {
        createItem(owner, "Drill", "Electric tool", true);

        flushAndClear();

        assertTrue(itemService.search(text).isEmpty());
    }

    @Test
    void searchShouldReturnEmptyListWhenNothingMatches() {
        createItem(owner, "Drill", "Electric tool", true);

        flushAndClear();

        assertTrue(itemService.search("bicycle").isEmpty());
    }

    @Test
    void findAllShouldReturnItemsFromDifferentOwners() {
        Item firstItem = createItem(
                owner, "Drill", "Electric tool", true);

        Item secondItem = createItem(
                anotherUser, "Hammer", "Hand tool", false);

        flushAndClear();

        List<ItemDto> result = itemService.findAll();

        assertEquals(2, result.size());

        List<Long> ids = result.stream()
                .map(ItemDto::getId)
                .toList();

        assertTrue(ids.contains(firstItem.getId()));
        assertTrue(ids.contains(secondItem.getId()));
    }

    @Test
    void createCommentShouldSaveCommentAfterCompletedBooking() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        createBooking(item, booker,
                now.minusDays(3), now.minusDays(2),
                BookingStatus.APPROVED);

        flushAndClear();

        CommentRequestDto dto = new CommentRequestDto();
        dto.setText("Great tool");

        CommentDto result = itemService.createComment(
                booker.getId(), item.getId(), dto);

        flushAndClear();

        assertNotNull(result.getId());

        Comment savedComment = commentRepository
                .findById(result.getId())
                .orElseThrow();

        assertEquals("Great tool", savedComment.getText());
        assertEquals(booker.getId(),
                savedComment.getAuthor().getId());
        assertEquals(item.getId(),
                savedComment.getItem().getId());
        assertNotNull(savedComment.getCreated());

        assertEquals("Great tool", result.getText());
        assertEquals("Alex", result.getAuthorName());
        assertNotNull(result.getCreated());

        ItemWithBookingsDto itemResult = itemService.findById(
                owner.getId(), item.getId());

        assertEquals(1, itemResult.getComments().size());
        assertEquals(result.getId(),
                itemResult.getComments().getFirst().getId());
    }

    @Test
    void createCommentShouldThrowWithoutBooking() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        flushAndClear();

        CommentRequestDto dto = new CommentRequestDto();
        dto.setText("Great tool");

        assertThrows(ValidationException.class,
                () -> itemService.createComment(
                        booker.getId(), item.getId(), dto));
    }

    @Test
    void createCommentShouldThrowBeforeBookingEnds() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        createBooking(item, booker,
                now.minusDays(1), now.plusDays(1),
                BookingStatus.APPROVED);

        flushAndClear();

        CommentRequestDto dto = new CommentRequestDto();
        dto.setText("Great tool");

        assertThrows(ValidationException.class,
                () -> itemService.createComment(
                        booker.getId(), item.getId(), dto));
    }

    @Test
    void createCommentShouldThrowAfterRejectedBooking() {
        Item item = createItem(
                owner, "Drill", "Electric tool", true);

        createBooking(item, booker,
                now.minusDays(3), now.minusDays(2),
                BookingStatus.REJECTED);

        flushAndClear();

        CommentRequestDto dto = new CommentRequestDto();
        dto.setText("Great tool");

        assertThrows(ValidationException.class,
                () -> itemService.createComment(
                        booker.getId(), item.getId(), dto));
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private ItemDto createItemDto(
            String name, String description, boolean available) {

        ItemDto dto = new ItemDto();
        dto.setName(name);
        dto.setDescription(description);
        dto.setAvailable(available);
        return dto;
    }

    private Item createItem(
            User owner, String name,
            String description, boolean available) {

        Item item = new Item();
        item.setName(name);
        item.setDescription(description);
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

    private Comment createComment(
            Item item, User author,
            String text, LocalDateTime created) {

        Comment comment = new Comment();
        comment.setItem(item);
        comment.setAuthor(author);
        comment.setText(text);
        comment.setCreated(created);
        return commentRepository.save(comment);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}