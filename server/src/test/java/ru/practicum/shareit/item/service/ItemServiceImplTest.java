package ru.practicum.shareit.item.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.Comment;
import ru.practicum.shareit.item.CommentMapper;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.ItemMapper;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceImplTest {

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentMapper commentMapper;

    @Mock
    private ItemMapper itemMapper;

    @Mock
    private ItemRequestRepository itemRequestRepository;

    @InjectMocks
    private ItemServiceImpl itemService;

    private User owner;
    private User booker;
    private Item item;
    private ItemDto itemDto;
    private ItemWithBookingsDto itemWithBookingsDto;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        owner = createUser(1L, "Ivan");
        booker = createUser(2L, "Alex");

        item = createItem(1L, "Дрель", owner);

        itemDto = new ItemDto();
        itemDto.setId(1L);
        itemDto.setName(item.getName());
        itemDto.setDescription(item.getDescription());
        itemDto.setAvailable(true);

        itemWithBookingsDto = new ItemWithBookingsDto();
        itemWithBookingsDto.setId(1L);
        itemWithBookingsDto.setName(item.getName());

        now = LocalDateTime.now();
    }

    @Test
    void createShouldCreateItemWithoutRequest() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemMapper.toItem(itemDto))
                .thenReturn(item);
        when(itemRepository.save(item))
                .thenAnswer(invocation -> {
                    Item savedItem = invocation.getArgument(0);
                    assertNull(savedItem.getId());
                    savedItem.setId(1L);
                    return savedItem;
                });
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        ItemDto result = itemService.create(1L, itemDto);

        assertSame(itemDto, result);
        assertSame(owner, item.getOwner());
        assertNull(item.getRequest());

        verify(itemRepository).save(item);
        verifyNoInteractions(itemRequestRepository);
    }

    @Test
    void createShouldCreateItemWithRequest() {
        ItemRequest request = new ItemRequest();
        request.setId(10L);
        request.setRequestor(booker);

        itemDto.setRequestId(10L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemMapper.toItem(itemDto))
                .thenReturn(item);
        when(itemRequestRepository.findById(10L))
                .thenReturn(Optional.of(request));
        when(itemRepository.save(item))
                .thenReturn(item);
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        ItemDto result = itemService.create(1L, itemDto);

        assertSame(itemDto, result);
        assertSame(request, item.getRequest());
        assertSame(owner, item.getOwner());

        verify(itemRepository).save(item);
    }

    @Test
    void createShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.create(1L, itemDto));

        verifyNoInteractions(itemRepository,
                itemMapper, itemRequestRepository);
    }

    @Test
    void createShouldThrowWhenRequestNotFound() {
        itemDto.setRequestId(10L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemMapper.toItem(itemDto))
                .thenReturn(item);
        when(itemRequestRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.create(1L, itemDto));

        verifyNoInteractions(itemRepository);
        verify(itemMapper, never()).toItemDto(any(Item.class));
    }

    @Test
    void updateShouldUpdateAllFields() {
        ItemDto updateDto = new ItemDto();
        updateDto.setName("Шуруповёрт");
        updateDto.setDescription("Новое описание");
        updateDto.setAvailable(false);

        mockOwnerAndItem();
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        ItemDto result = itemService.update(1L, 1L, updateDto);

        assertSame(itemDto, result);
        assertEquals("Шуруповёрт", item.getName());
        assertEquals("Новое описание", item.getDescription());
        assertFalse(item.getAvailable());
        assertSame(owner, item.getOwner());
        assertEquals(1L, item.getId());

        verify(itemRepository, never()).save(any(Item.class));
    }

    @Test
    void updateShouldUpdateOnlyName() {
        ItemDto updateDto = new ItemDto();
        updateDto.setName("Молоток");

        mockOwnerAndItem();
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        itemService.update(1L, 1L, updateDto);

        assertEquals("Молоток", item.getName());
        assertEquals("Описание вещи", item.getDescription());
        assertTrue(item.getAvailable());
    }

    @Test
    void updateShouldUpdateOnlyDescription() {
        ItemDto updateDto = new ItemDto();
        updateDto.setDescription("Новое описание");

        mockOwnerAndItem();
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        itemService.update(1L, 1L, updateDto);

        assertEquals("Дрель", item.getName());
        assertEquals("Новое описание", item.getDescription());
        assertTrue(item.getAvailable());
    }

    @Test
    void updateShouldUpdateOnlyAvailability() {
        ItemDto updateDto = new ItemDto();
        updateDto.setAvailable(false);

        mockOwnerAndItem();
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        itemService.update(1L, 1L, updateDto);

        assertEquals("Дрель", item.getName());
        assertEquals("Описание вещи", item.getDescription());
        assertFalse(item.getAvailable());
    }

    @Test
    void updateShouldKeepFieldsWhenAllFieldsAreNull() {
        ItemDto updateDto = new ItemDto();

        mockOwnerAndItem();
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        itemService.update(1L, 1L, updateDto);

        assertEquals("Дрель", item.getName());
        assertEquals("Описание вещи", item.getDescription());
        assertTrue(item.getAvailable());
    }

    @Test
    void updateShouldNotChangeRequest() {
        ItemRequest request = new ItemRequest();
        request.setId(10L);
        item.setRequest(request);

        ItemDto updateDto = new ItemDto();
        updateDto.setRequestId(20L);

        mockOwnerAndItem();
        when(itemMapper.toItemDto(item))
                .thenReturn(itemDto);

        itemService.update(1L, 1L, updateDto);

        assertSame(request, item.getRequest());
        assertEquals(10L, item.getRequest().getId());

        verifyNoInteractions(itemRequestRepository);
    }

    @Test
    void updateShouldThrowWhenUserIsNotOwner() {
        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));

        assertThrows(NotFoundException.class,
                () -> itemService.update(2L, 1L, itemDto));

        verifyNoInteractions(itemMapper);
        verify(itemRepository, never()).save(any(Item.class));
    }

    @Test
    void updateShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.update(1L, 1L, itemDto));

        verifyNoInteractions(itemRepository, itemMapper);
    }

    @Test
    void updateShouldThrowWhenItemNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.update(1L, 1L, itemDto));

        verifyNoInteractions(itemMapper);
    }

    @Test
    void findByIdShouldReturnLastAndNextBookingsForOwner() {
        Booking oldBooking = createBooking(
                1L, item, now.minusDays(5), now.minusDays(4));

        Booking lastBooking = createBooking(
                2L, item, now.minusDays(2), now.minusDays(1));

        Booking nextBooking = createBooking(
                3L, item, now.plusDays(1), now.plusDays(2));

        Booking laterBooking = createBooking(
                4L, item, now.plusDays(3), now.plusDays(4));

        Comment comment = createComment(1L, item);
        List<Comment> comments = List.of(comment);

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
        when(commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(List.of(1L)))
                .thenReturn(comments);
        when(bookingRepository
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        List.of(1L), BookingStatus.APPROVED))
                .thenReturn(List.of(oldBooking, lastBooking,
                        nextBooking, laterBooking));
        when(itemMapper.toItemWithBookingsDto(
                item, lastBooking, nextBooking, comments))
                .thenReturn(itemWithBookingsDto);

        ItemWithBookingsDto result = itemService.findById(1L, 1L);

        assertSame(itemWithBookingsDto, result);

        verify(itemMapper).toItemWithBookingsDto(
                item, lastBooking, nextBooking, comments);
    }

    @Test
    void findByIdShouldReturnOnlyLastBooking() {
        Booking lastBooking = createBooking(
                1L, item, now.minusDays(2), now.minusDays(1));

        mockOwnerItemDetails(List.of(lastBooking), List.of());

        when(itemMapper.toItemWithBookingsDto(
                item, lastBooking, null, List.of()))
                .thenReturn(itemWithBookingsDto);

        assertSame(itemWithBookingsDto,
                itemService.findById(1L, 1L));

        verify(itemMapper).toItemWithBookingsDto(
                item, lastBooking, null, List.of());
    }

    @Test
    void findByIdShouldReturnOnlyNextBooking() {
        Booking nextBooking = createBooking(
                1L, item, now.plusDays(1), now.plusDays(2));

        mockOwnerItemDetails(List.of(nextBooking), List.of());

        when(itemMapper.toItemWithBookingsDto(
                item, null, nextBooking, List.of()))
                .thenReturn(itemWithBookingsDto);

        assertSame(itemWithBookingsDto,
                itemService.findById(1L, 1L));

        verify(itemMapper).toItemWithBookingsDto(
                item, null, nextBooking, List.of());
    }

    @Test
    void findByIdShouldTreatCurrentBookingAsLastBooking() {
        Booking currentBooking = createBooking(
                1L, item, now.minusDays(1), now.plusDays(1));

        mockOwnerItemDetails(List.of(currentBooking), List.of());

        when(itemMapper.toItemWithBookingsDto(
                item, currentBooking, null, List.of()))
                .thenReturn(itemWithBookingsDto);

        assertSame(itemWithBookingsDto,
                itemService.findById(1L, 1L));

        verify(itemMapper).toItemWithBookingsDto(
                item, currentBooking, null, List.of());
    }

    @Test
    void findByIdShouldReturnItemWithoutBookings() {
        mockOwnerItemDetails(List.of(), List.of());

        when(itemMapper.toItemWithBookingsDto(
                item, null, null, List.of()))
                .thenReturn(itemWithBookingsDto);

        assertSame(itemWithBookingsDto,
                itemService.findById(1L, 1L));

        verify(itemMapper).toItemWithBookingsDto(
                item, null, null, List.of());
    }

    @Test
    void findByIdShouldHideBookingsFromNonOwner() {
        Comment comment = createComment(1L, item);
        List<Comment> comments = List.of(comment);

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
        when(commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(List.of(1L)))
                .thenReturn(comments);
        when(itemMapper.toItemWithBookingsDto(
                item, null, null, comments))
                .thenReturn(itemWithBookingsDto);

        ItemWithBookingsDto result = itemService.findById(2L, 1L);

        assertSame(itemWithBookingsDto, result);

        verifyNoInteractions(bookingRepository);
        verify(itemMapper).toItemWithBookingsDto(
                item, null, null, comments);
    }

    @Test
    void findByIdShouldThrowWhenItemNotFound() {
        when(itemRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.findById(1L, 1L));

        verifyNoInteractions(bookingRepository,
                commentRepository, itemMapper);
    }

    @Test
    void findAllByOwnerIdShouldGroupBookingsAndCommentsByItem() {
        Item secondItem = createItem(2L, "Молоток", owner);
        Item thirdItem = createItem(3L, "Пила", owner);

        Booking lastBooking = createBooking(
                1L, item, now.minusDays(2), now.minusDays(1));

        Booking nextBooking = createBooking(
                2L, secondItem, now.plusDays(1), now.plusDays(2));

        Comment firstComment = createComment(1L, item);
        Comment secondComment = createComment(2L, secondItem);

        ItemWithBookingsDto secondDto = new ItemWithBookingsDto();
        secondDto.setId(2L);

        ItemWithBookingsDto thirdDto = new ItemWithBookingsDto();
        thirdDto.setId(3L);

        List<Long> itemIds = List.of(1L, 2L, 3L);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemRepository.findAllByOwner_IdOrderByIdAsc(1L))
                .thenReturn(List.of(item, secondItem, thirdItem));
        when(bookingRepository
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        itemIds, BookingStatus.APPROVED))
                .thenReturn(List.of(lastBooking, nextBooking));
        when(commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(itemIds))
                .thenReturn(List.of(firstComment, secondComment));

        when(itemMapper.toItemWithBookingsDto(
                item, lastBooking, null, List.of(firstComment)))
                .thenReturn(itemWithBookingsDto);
        when(itemMapper.toItemWithBookingsDto(
                secondItem, null, nextBooking, List.of(secondComment)))
                .thenReturn(secondDto);
        when(itemMapper.toItemWithBookingsDto(
                thirdItem, null, null, List.of()))
                .thenReturn(thirdDto);

        List<ItemWithBookingsDto> result =
                itemService.findAllByOwnerId(1L);

        assertEquals(List.of(
                itemWithBookingsDto, secondDto, thirdDto), result);

        verify(bookingRepository)
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        itemIds, BookingStatus.APPROVED);
        verify(commentRepository)
                .findAllByItem_IdInOrderByCreatedAsc(itemIds);

        verify(itemMapper).toItemWithBookingsDto(
                item, lastBooking, null, List.of(firstComment));
        verify(itemMapper).toItemWithBookingsDto(
                secondItem, null, nextBooking, List.of(secondComment));
        verify(itemMapper).toItemWithBookingsDto(
                thirdItem, null, null, List.of());
    }

    @Test
    void findAllByOwnerIdShouldReturnItemsWithoutBookingsAndComments() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemRepository.findAllByOwner_IdOrderByIdAsc(1L))
                .thenReturn(List.of(item));
        when(bookingRepository
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        List.of(1L), BookingStatus.APPROVED))
                .thenReturn(List.of());
        when(commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(List.of(1L)))
                .thenReturn(List.of());
        when(itemMapper.toItemWithBookingsDto(
                item, null, null, List.of()))
                .thenReturn(itemWithBookingsDto);

        assertEquals(List.of(itemWithBookingsDto),
                itemService.findAllByOwnerId(1L));
    }

    @Test
    void findAllByOwnerIdShouldReturnEmptyList() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemRepository.findAllByOwner_IdOrderByIdAsc(1L))
                .thenReturn(List.of());

        assertTrue(itemService.findAllByOwnerId(1L).isEmpty());

        verifyNoInteractions(bookingRepository,
                commentRepository, itemMapper);
    }

    @Test
    void findAllByOwnerIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.findAllByOwnerId(1L));

        verifyNoInteractions(itemRepository,
                bookingRepository, commentRepository, itemMapper);
    }

    @Test
    void searchShouldReturnMatchingItems() {
        when(itemRepository.search("дрель"))
                .thenReturn(List.of(item));
        when(itemMapper.toItemDtoList(List.of(item)))
                .thenReturn(List.of(itemDto));

        List<ItemDto> result = itemService.search("дрель");

        assertEquals(List.of(itemDto), result);

        verify(itemRepository).search("дрель");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void searchShouldReturnEmptyListForBlankText(String text) {
        assertTrue(itemService.search(text).isEmpty());

        verifyNoInteractions(itemRepository, itemMapper);
    }

    @Test
    void searchShouldReturnEmptyListWhenNothingFound() {
        when(itemRepository.search("Телевизор"))
                .thenReturn(List.of());
        when(itemMapper.toItemDtoList(List.of()))
                .thenReturn(List.of());

        assertTrue(itemService.search("Телевизор").isEmpty());
    }

    @Test
    void findAllShouldReturnItems() {
        when(itemRepository.findAll())
                .thenReturn(List.of(item));
        when(itemMapper.toItemDtoList(List.of(item)))
                .thenReturn(List.of(itemDto));

        assertEquals(List.of(itemDto), itemService.findAll());

        verify(itemRepository).findAll();
    }

    @Test
    void findAllShouldReturnEmptyList() {
        when(itemRepository.findAll())
                .thenReturn(List.of());
        when(itemMapper.toItemDtoList(List.of()))
                .thenReturn(List.of());

        assertTrue(itemService.findAll().isEmpty());
    }

    @Test
    void createCommentShouldCreateCommentAfterCompletedBooking() {
        CommentRequestDto commentRequestDto = new CommentRequestDto();
        commentRequestDto.setText("Отличная дрель");

        Comment comment = new Comment();
        comment.setText(commentRequestDto.getText());

        CommentDto commentDto = new CommentDto();
        commentDto.setId(1L);
        commentDto.setText(commentRequestDto.getText());

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
        when(bookingRepository
                .existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
                        eq(2L), eq(1L), eq(BookingStatus.APPROVED),
                        any(LocalDateTime.class)))
                .thenReturn(true);
        when(commentMapper.toComment(commentRequestDto))
                .thenReturn(comment);
        when(commentRepository.save(comment))
                .thenReturn(comment);
        when(commentMapper.toCommentDto(comment))
                .thenReturn(commentDto);

        LocalDateTime before = LocalDateTime.now();

        CommentDto result =
                itemService.createComment(2L, 1L, commentRequestDto);

        LocalDateTime after = LocalDateTime.now();

        ArgumentCaptor<Comment> captor =
                ArgumentCaptor.forClass(Comment.class);

        verify(commentRepository).save(captor.capture());

        Comment savedComment = captor.getValue();

        assertSame(commentDto, result);
        assertSame(booker, savedComment.getAuthor());
        assertSame(item, savedComment.getItem());
        assertEquals("Отличная дрель", savedComment.getText());
        assertNotNull(savedComment.getCreated());
        assertFalse(savedComment.getCreated().isBefore(before));
        assertFalse(savedComment.getCreated().isAfter(after));

        verify(bookingRepository)
                .existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
                        2L, 1L, BookingStatus.APPROVED,
                        savedComment.getCreated());
    }

    @Test
    void createCommentShouldThrowWithoutCompletedBooking() {
        CommentRequestDto commentRequestDto = new CommentRequestDto();
        commentRequestDto.setText("Комментарий");

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
        when(bookingRepository
                .existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
                        eq(2L), eq(1L), eq(BookingStatus.APPROVED),
                        any(LocalDateTime.class)))
                .thenReturn(false);

        assertThrows(ValidationException.class,
                () -> itemService.createComment(
                        2L, 1L, commentRequestDto));

        verifyNoInteractions(commentRepository, commentMapper);
    }

    @Test
    void createCommentShouldThrowWhenUserNotFound() {
        CommentRequestDto commentRequestDto = new CommentRequestDto();

        when(userRepository.findById(2L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.createComment(
                        2L, 1L, commentRequestDto));

        verifyNoInteractions(itemRepository, bookingRepository,
                commentRepository, commentMapper);
    }

    @Test
    void createCommentShouldThrowWhenItemNotFound() {
        CommentRequestDto commentRequestDto = new CommentRequestDto();

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(booker));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemService.createComment(
                        2L, 1L, commentRequestDto));

        verifyNoInteractions(bookingRepository,
                commentRepository, commentMapper);
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@example.com");
        return user;
    }

    private Item createItem(Long id, String name, User owner) {
        Item item = new Item();
        item.setId(id);
        item.setName(name);
        item.setDescription("Описание вещи");
        item.setAvailable(true);
        item.setOwner(owner);
        return item;
    }

    private Booking createBooking(
            Long id, Item item, LocalDateTime start, LocalDateTime end) {

        Booking booking = new Booking();
        booking.setId(id);
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(start);
        booking.setEnd(end);
        booking.setStatus(BookingStatus.APPROVED);
        return booking;
    }

    private Comment createComment(Long id, Item item) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setItem(item);
        comment.setAuthor(booker);
        comment.setText("Хорошая вещь");
        comment.setCreated(now.minusHours(1));
        return comment;
    }

    private void mockOwnerAndItem() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(owner));
        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
    }

    private void mockOwnerItemDetails(
            List<Booking> bookings, List<Comment> comments) {

        when(itemRepository.findById(1L))
                .thenReturn(Optional.of(item));
        when(commentRepository
                .findAllByItem_IdInOrderByCreatedAsc(List.of(1L)))
                .thenReturn(comments);
        when(bookingRepository
                .findAllByItem_IdInAndStatusOrderByStartAsc(
                        List.of(1L), BookingStatus.APPROVED))
                .thenReturn(bookings);
    }
}