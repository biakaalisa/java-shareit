package ru.practicum.shareit.item;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingShortDto;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.CommentRequestDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.item.service.ItemService;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemService itemService;

    private ItemDto itemDto;
    private ItemWithBookingsDto itemWithBookingsDto;
    private CommentDto commentDto;

    @BeforeEach
    void setUp() {
        itemDto = createItemDto(
                1L, "Drill", "Electric tool", true, null);

        itemWithBookingsDto = new ItemWithBookingsDto();
        itemWithBookingsDto.setId(1L);
        itemWithBookingsDto.setName("Drill");
        itemWithBookingsDto.setDescription("Electric tool");
        itemWithBookingsDto.setAvailable(true);

        commentDto = new CommentDto();
        commentDto.setId(1L);
        commentDto.setText("Great tool");
        commentDto.setAuthorName("Alex");
        commentDto.setCreated(
                LocalDateTime.of(2026, 12, 20, 12, 30));
    }

    @Test
    void createShouldReturnCreatedItem() throws Exception {
        ItemDto request = createItemDto(
                null, "Drill", "Electric tool", true, null);

        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenReturn(itemDto);

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Drill"))
                .andExpect(jsonPath("$.description")
                        .value("Electric tool"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.requestId").doesNotExist());

        ArgumentCaptor<ItemDto> captor =
                ArgumentCaptor.forClass(ItemDto.class);

        verify(itemService).create(eq(1L), captor.capture());

        ItemDto captured = captor.getValue();

        assertNull(captured.getId());
        assertEquals("Drill", captured.getName());
        assertEquals("Electric tool", captured.getDescription());
        assertEquals(Boolean.TRUE, captured.getAvailable());
        assertNull(captured.getRequestId());
    }

    @Test
    void createShouldAcceptRequestId() throws Exception {
        ItemDto request = createItemDto(
                null, "Drill", "Electric tool", true, 10L);

        itemDto.setRequestId(10L);

        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenReturn(itemDto);

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.requestId").value(10));

        ArgumentCaptor<ItemDto> captor =
                ArgumentCaptor.forClass(ItemDto.class);

        verify(itemService).create(eq(1L), captor.capture());

        assertEquals(10L, captor.getValue().getRequestId());
    }

    @Test
    void createShouldReturnNotFoundWhenUserDoesNotExist()
            throws Exception {

        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(itemService).create(eq(1L), any(ItemDto.class));
    }

    @Test
    void createShouldReturnNotFoundWhenRequestDoesNotExist()
            throws Exception {

        itemDto.setRequestId(10L);

        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenThrow(new NotFoundException(
                        "Запрос не найден"));

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Запрос не найден"));

        verify(itemService).create(eq(1L), any(ItemDto.class));
    }

    @Test
    void createShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemService);
    }

    @Test
    void createShouldReturnBadRequestWithoutBody()
            throws Exception {

        mockMvc.perform(post("/items")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemService);
    }

    @Test
    void updateShouldReturnUpdatedItem() throws Exception {
        ItemDto request = createItemDto(
                null, "New drill", "New description", false, null);

        ItemDto updatedItem = createItemDto(
                1L, "New drill", "New description", false, null);

        when(itemService.update(
                eq(1L), eq(1L), any(ItemDto.class)))
                .thenReturn(updatedItem);

        mockMvc.perform(patch("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("New drill"))
                .andExpect(jsonPath("$.description")
                        .value("New description"))
                .andExpect(jsonPath("$.available").value(false));

        ArgumentCaptor<ItemDto> captor =
                ArgumentCaptor.forClass(ItemDto.class);

        verify(itemService).update(
                eq(1L), eq(1L), captor.capture());

        assertEquals("New drill", captor.getValue().getName());
        assertEquals("New description",
                captor.getValue().getDescription());
        assertEquals(Boolean.FALSE,
                captor.getValue().getAvailable());
    }

    @Test
    void updateShouldAcceptPartialRequest() throws Exception {
        itemDto.setAvailable(false);

        when(itemService.update(
                eq(1L), eq(1L), any(ItemDto.class)))
                .thenReturn(itemDto);

        mockMvc.perform(patch("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Drill"))
                .andExpect(jsonPath("$.available").value(false));

        ArgumentCaptor<ItemDto> captor =
                ArgumentCaptor.forClass(ItemDto.class);

        verify(itemService).update(
                eq(1L), eq(1L), captor.capture());

        assertNull(captor.getValue().getName());
        assertNull(captor.getValue().getDescription());
        assertEquals(Boolean.FALSE,
                captor.getValue().getAvailable());
    }

    @Test
    void updateShouldReturnNotFoundWhenUserIsNotOwner()
            throws Exception {

        when(itemService.update(
                eq(2L), eq(1L), any(ItemDto.class)))
                .thenThrow(new NotFoundException(
                        "Пользователь не является владельцем вещи"));

        mockMvc.perform(patch("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не является владельцем вещи"));

        verify(itemService).update(
                eq(2L), eq(1L), any(ItemDto.class));
    }

    @Test
    void updateShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(patch("/items/{itemId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(itemDto)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void findByIdShouldReturnItemWithBookingsAndComments()
            throws Exception {

        itemWithBookingsDto.setLastBooking(
                createBookingShortDto(10L, 2L));

        itemWithBookingsDto.setNextBooking(
                createBookingShortDto(11L, 3L));

        itemWithBookingsDto.setComments(List.of(commentDto));

        when(itemService.findById(1L, 1L))
                .thenReturn(itemWithBookingsDto);

        mockMvc.perform(get("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Drill"))
                .andExpect(jsonPath("$.description")
                        .value("Electric tool"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.lastBooking.id").value(10))
                .andExpect(jsonPath("$.lastBooking.bookerId").value(2))
                .andExpect(jsonPath("$.nextBooking.id").value(11))
                .andExpect(jsonPath("$.nextBooking.bookerId").value(3))
                .andExpect(jsonPath("$.comments.length()").value(1))
                .andExpect(jsonPath("$.comments[0].id").value(1))
                .andExpect(jsonPath("$.comments[0].text")
                        .value("Great tool"))
                .andExpect(jsonPath("$.comments[0].authorName")
                        .value("Alex"))
                .andExpect(jsonPath("$.comments[0].created")
                        .value("2026-12-20T12:30:00"));

        verify(itemService).findById(1L, 1L);
    }

    @Test
    void findByIdShouldReturnItemWithoutBookings()
            throws Exception {

        when(itemService.findById(2L, 1L))
                .thenReturn(itemWithBookingsDto);

        mockMvc.perform(get("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.lastBooking").doesNotExist())
                .andExpect(jsonPath("$.nextBooking").doesNotExist())
                .andExpect(jsonPath("$.comments").isArray())
                .andExpect(jsonPath("$.comments.length()").value(0));

        verify(itemService).findById(2L, 1L);
    }

    @Test
    void findByIdShouldReturnNotFound() throws Exception {
        when(itemService.findById(1L, 1L))
                .thenThrow(new NotFoundException("Вещь не найдена"));

        mockMvc.perform(get("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Вещь не найдена"));

        verify(itemService).findById(1L, 1L);
    }

    @Test
    void findByIdShouldReturnBadRequestForInvalidItemId()
            throws Exception {

        mockMvc.perform(get("/items/{itemId}", "abc")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemService);
    }

    @Test
    void findByIdShouldReturnBadRequestForInvalidUserHeader()
            throws Exception {

        mockMvc.perform(get("/items/{itemId}", 1L)
                        .header(USER_ID_HEADER, "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void findByIdShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(get("/items/{itemId}", 1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void findAllByOwnerIdShouldReturnOwnerItems()
            throws Exception {

        ItemWithBookingsDto secondItem = new ItemWithBookingsDto();
        secondItem.setId(2L);
        secondItem.setName("Hammer");
        secondItem.setDescription("Hand tool");
        secondItem.setAvailable(false);

        when(itemService.findAllByOwnerId(1L))
                .thenReturn(List.of(itemWithBookingsDto, secondItem));

        mockMvc.perform(get("/items")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Drill"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Hammer"))
                .andExpect(jsonPath("$[1].available").value(false));

        verify(itemService).findAllByOwnerId(1L);
    }

    @Test
    void findAllByOwnerIdShouldReturnEmptyArray()
            throws Exception {

        when(itemService.findAllByOwnerId(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/items")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(itemService).findAllByOwnerId(1L);
    }

    @Test
    void findAllByOwnerIdShouldReturnNotFound()
            throws Exception {

        when(itemService.findAllByOwnerId(1L))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/items")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(itemService).findAllByOwnerId(1L);
    }

    @Test
    void findAllByOwnerIdShouldReturnBadRequestWithoutHeader()
            throws Exception {

        mockMvc.perform(get("/items"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void searchShouldReturnMatchingItems() throws Exception {
        when(itemService.search("drill"))
                .thenReturn(List.of(itemDto));

        mockMvc.perform(get("/items/search")
                        .param("text", "drill"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Drill"))
                .andExpect(jsonPath("$[0].available").value(true));

        verify(itemService).search("drill");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void searchShouldAcceptBlankText(String text)
            throws Exception {

        when(itemService.search(text))
                .thenReturn(List.of());

        mockMvc.perform(get("/items/search")
                        .param("text", text))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(itemService).search(text);
    }

    @Test
    void searchShouldReturnEmptyArrayWhenNothingMatches()
            throws Exception {

        when(itemService.search("bicycle"))
                .thenReturn(List.of());

        mockMvc.perform(get("/items/search")
                        .param("text", "bicycle"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(itemService).search("bicycle");
    }

    @Test
    void searchShouldReturnBadRequestWithoutTextParameter()
            throws Exception {

        mockMvc.perform(get("/items/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemService);
    }

    @Test
    void findAllShouldReturnAllItems() throws Exception {
        ItemDto secondItem = createItemDto(
                2L, "Hammer", "Hand tool", false, null);

        when(itemService.findAll())
                .thenReturn(List.of(itemDto, secondItem));

        mockMvc.perform(get("/items/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].available").value(false));

        verify(itemService).findAll();
    }

    @Test
    void findAllShouldReturnEmptyArray() throws Exception {
        when(itemService.findAll())
                .thenReturn(List.of());

        mockMvc.perform(get("/items/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(itemService).findAll();
    }

    @Test
    void createCommentShouldReturnCreatedComment()
            throws Exception {

        CommentRequestDto request = new CommentRequestDto();
        request.setText("Great tool");

        when(itemService.createComment(
                eq(2L), eq(1L), any(CommentRequestDto.class)))
                .thenReturn(commentDto);

        mockMvc.perform(post("/items/{itemId}/comment", 1L)
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.text").value("Great tool"))
                .andExpect(jsonPath("$.authorName").value("Alex"))
                .andExpect(jsonPath("$.created")
                        .value("2026-12-20T12:30:00"));

        ArgumentCaptor<CommentRequestDto> captor =
                ArgumentCaptor.forClass(CommentRequestDto.class);

        verify(itemService).createComment(
                eq(2L), eq(1L), captor.capture());

        assertEquals("Great tool", captor.getValue().getText());
    }

    @Test
    void createCommentShouldReturnBadRequestWithoutCompletedBooking()
            throws Exception {

        when(itemService.createComment(
                eq(2L), eq(1L), any(CommentRequestDto.class)))
                .thenThrow(new ValidationException(
                        "Пользователь не завершил аренду данной вещи"));

        mockMvc.perform(post("/items/{itemId}/comment", 1L)
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Great tool\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не завершил аренду данной вещи"));

        verify(itemService).createComment(
                eq(2L), eq(1L), any(CommentRequestDto.class));
    }

    @Test
    void createCommentShouldReturnNotFoundWhenItemDoesNotExist()
            throws Exception {

        when(itemService.createComment(
                eq(2L), eq(1L), any(CommentRequestDto.class)))
                .thenThrow(new NotFoundException("Вещь не найдена"));

        mockMvc.perform(post("/items/{itemId}/comment", 1L)
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Great tool\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Вещь не найдена"));

        verify(itemService).createComment(
                eq(2L), eq(1L), any(CommentRequestDto.class));
    }

    @Test
    void createCommentShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(post("/items/{itemId}/comment", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Great tool\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void createCommentShouldReturnBadRequestWithoutBody()
            throws Exception {

        mockMvc.perform(post("/items/{itemId}/comment", 1L)
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    private ItemDto createItemDto(
            Long id, String name, String description,
            boolean available, Long requestId) {

        ItemDto dto = new ItemDto();
        dto.setId(id);
        dto.setName(name);
        dto.setDescription(description);
        dto.setAvailable(available);
        dto.setRequestId(requestId);
        return dto;
    }

    private BookingShortDto createBookingShortDto(
            Long id, Long bookerId) {

        BookingShortDto dto = new BookingShortDto();
        dto.setId(id);
        dto.setBookerId(bookerId);
        return dto;
    }
}
