package ru.practicum.shareit.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.booking.service.BookingService;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.ValidationException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingService bookingService;

    private BookingDto bookingDto;
    private BookingRequestDto bookingRequestDto;
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        start = LocalDateTime.of(2027, 1, 10, 12, 0);
        end = LocalDateTime.of(2027, 1, 12, 12, 0);

        ItemDto itemDto = new ItemDto();
        itemDto.setId(10L);
        itemDto.setName("Drill");
        itemDto.setDescription("Electric tool");
        itemDto.setAvailable(true);

        UserDto bookerDto = new UserDto();
        bookerDto.setId(2L);
        bookerDto.setName("Alex");
        bookerDto.setEmail("alex@example.com");

        bookingDto = new BookingDto();
        bookingDto.setId(1L);
        bookingDto.setStart(start);
        bookingDto.setEnd(end);
        bookingDto.setItem(itemDto);
        bookingDto.setBooker(bookerDto);
        bookingDto.setStatus(BookingStatus.WAITING);

        bookingRequestDto = new BookingRequestDto();
        bookingRequestDto.setItemId(10L);
        bookingRequestDto.setStart(start);
        bookingRequestDto.setEnd(end);
    }

    @Test
    void createShouldReturnCreatedBooking() throws Exception {
        when(bookingService.create(
                eq(2L), any(BookingRequestDto.class)))
                .thenReturn(bookingDto);

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingRequestDto)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.start")
                        .value("2027-01-10T12:00:00"))
                .andExpect(jsonPath("$.end")
                        .value("2027-01-12T12:00:00"))
                .andExpect(jsonPath("$.item.id").value(10))
                .andExpect(jsonPath("$.item.name").value("Drill"))
                .andExpect(jsonPath("$.booker.id").value(2))
                .andExpect(jsonPath("$.booker.name").value("Alex"))
                .andExpect(jsonPath("$.booker.email")
                        .value("alex@example.com"));

        ArgumentCaptor<BookingRequestDto> captor =
                ArgumentCaptor.forClass(BookingRequestDto.class);

        verify(bookingService).create(eq(2L), captor.capture());

        BookingRequestDto captured = captor.getValue();

        assertEquals(10L, captured.getItemId());
        assertEquals(start, captured.getStart());
        assertEquals(end, captured.getEnd());
    }

    @Test
    void createShouldReturnNotFoundWhenUserDoesNotExist()
            throws Exception {

        when(bookingService.create(
                eq(2L), any(BookingRequestDto.class)))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingRequestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(bookingService).create(
                eq(2L), any(BookingRequestDto.class));
    }

    @Test
    void createShouldReturnNotFoundWhenItemDoesNotExist()
            throws Exception {

        when(bookingService.create(
                eq(2L), any(BookingRequestDto.class)))
                .thenThrow(new NotFoundException(
                        "Вещь не найдена"));

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingRequestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Вещь не найдена"));

        verify(bookingService).create(
                eq(2L), any(BookingRequestDto.class));
    }

    @Test
    void createShouldReturnBadRequestWhenItemUnavailable()
            throws Exception {

        when(bookingService.create(
                eq(2L), any(BookingRequestDto.class)))
                .thenThrow(new ValidationException(
                        "Вещь недоступна для бронирования"));

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingRequestDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Вещь недоступна для бронирования"));

        verify(bookingService).create(
                eq(2L), any(BookingRequestDto.class));
    }

    @Test
    void createShouldReturnNotFoundWhenBookingOwnItem()
            throws Exception {

        when(bookingService.create(
                eq(1L), any(BookingRequestDto.class)))
                .thenThrow(new NotFoundException(
                        "Нельзя бронировать собственную вещь"));

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingRequestDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Нельзя бронировать собственную вещь"));

        verify(bookingService).create(
                eq(1L), any(BookingRequestDto.class));
    }

    @Test
    void createShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(post("/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                bookingRequestDto)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void createShouldReturnBadRequestWithoutBody()
            throws Exception {

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void createShouldReturnBadRequestForInvalidDateFormat()
            throws Exception {

        mockMvc.perform(post("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"
                                + "\"itemId\": 10,"
                                + "\"start\": \"invalid-date\","
                                + "\"end\": \"2027-01-12T12:00:00\""
                                + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(bookingService);
    }

    @ParameterizedTest
    @CsvSource({
            "true, APPROVED",
            "false, REJECTED"
    })
    void approveShouldReturnUpdatedBooking(
            boolean approved, BookingStatus expectedStatus)
            throws Exception {

        bookingDto.setStatus(expectedStatus);

        when(bookingService.approve(1L, 1L, approved))
                .thenReturn(bookingDto);

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 1L)
                        .param("approved", String.valueOf(approved)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status")
                        .value(expectedStatus.name()));

        verify(bookingService).approve(1L, 1L, approved);
    }

    @Test
    void approveShouldReturnForbiddenWhenUserIsNotOwner()
            throws Exception {

        when(bookingService.approve(2L, 1L, true))
                .thenThrow(new ForbiddenException(
                        "Пользователь не является владельцем вещи"));

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 2L)
                        .param("approved", "true"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не является владельцем вещи"));

        verify(bookingService).approve(2L, 1L, true);
    }

    @Test
    void approveShouldReturnBadRequestWhenAlreadyProcessed()
            throws Exception {

        when(bookingService.approve(1L, 1L, true))
                .thenThrow(new ValidationException(
                        "Бронирование уже обработано"));

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 1L)
                        .param("approved", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Бронирование уже обработано"));

        verify(bookingService).approve(1L, 1L, true);
    }

    @Test
    void approveShouldReturnNotFound() throws Exception {
        when(bookingService.approve(1L, 1L, true))
                .thenThrow(new NotFoundException(
                        "Бронирование не найдено"));

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 1L)
                        .param("approved", "true"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Бронирование не найдено"));

        verify(bookingService).approve(1L, 1L, true);
    }

    @Test
    void approveShouldReturnBadRequestWithoutApprovedParameter()
            throws Exception {

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void approveShouldReturnBadRequestForInvalidApprovedParameter()
            throws Exception {

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 1L)
                        .param("approved", "invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void approveShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(patch("/bookings/{bookingId}", 1L)
                        .param("approved", "true"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void approveShouldReturnBadRequestForInvalidBookingId()
            throws Exception {

        mockMvc.perform(patch("/bookings/{bookingId}", "abc")
                        .header(USER_ID_HEADER, 1L)
                        .param("approved", "true"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void findByIdShouldReturnBooking() throws Exception {
        bookingDto.setStatus(BookingStatus.APPROVED);

        when(bookingService.findById(2L, 1L))
                .thenReturn(bookingDto);

        mockMvc.perform(get("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.item.id").value(10))
                .andExpect(jsonPath("$.item.name").value("Drill"))
                .andExpect(jsonPath("$.booker.id").value(2))
                .andExpect(jsonPath("$.booker.name").value("Alex"))
                .andExpect(jsonPath("$.start")
                        .value("2027-01-10T12:00:00"))
                .andExpect(jsonPath("$.end")
                        .value("2027-01-12T12:00:00"));

        verify(bookingService).findById(2L, 1L);
    }

    @Test
    void findByIdShouldReturnNotFound() throws Exception {
        when(bookingService.findById(2L, 1L))
                .thenThrow(new NotFoundException(
                        "Бронирование не найдено"));

        mockMvc.perform(get("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Бронирование не найдено"));

        verify(bookingService).findById(2L, 1L);
    }

    @Test
    void findByIdShouldReturnBadRequestForInvalidBookingId()
            throws Exception {

        mockMvc.perform(get("/bookings/{bookingId}", "abc")
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void findByIdShouldReturnBadRequestForInvalidUserHeader()
            throws Exception {

        mockMvc.perform(get("/bookings/{bookingId}", 1L)
                        .header(USER_ID_HEADER, "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void findByIdShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(get("/bookings/{bookingId}", 1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByBookerIdShouldAcceptAllStates(
            BookingState state) throws Exception {

        when(bookingService.findAllByBookerId(2L, state))
                .thenReturn(List.of(bookingDto));

        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2L)
                        .param("state", state.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].booker.id").value(2));

        verify(bookingService).findAllByBookerId(2L, state);
    }

    @Test
    void findAllByBookerIdShouldUseAllStateByDefault()
            throws Exception {

        when(bookingService.findAllByBookerId(
                2L, BookingState.ALL))
                .thenReturn(List.of(bookingDto));

        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(bookingService).findAllByBookerId(
                2L, BookingState.ALL);
    }

    @Test
    void findAllByBookerIdShouldReturnEmptyArray()
            throws Exception {

        when(bookingService.findAllByBookerId(
                2L, BookingState.ALL))
                .thenReturn(List.of());

        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(bookingService).findAllByBookerId(
                2L, BookingState.ALL);
    }

    @Test
    void findAllByBookerIdShouldReturnNotFound()
            throws Exception {

        when(bookingService.findAllByBookerId(
                2L, BookingState.ALL))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/bookings")
                        .header(USER_ID_HEADER, 2L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(bookingService).findAllByBookerId(
                2L, BookingState.ALL);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByOwnerIdShouldAcceptAllStates(
            BookingState state) throws Exception {

        when(bookingService.findAllByOwnerId(1L, state))
                .thenReturn(List.of(bookingDto));

        mockMvc.perform(get("/bookings/owner")
                        .header(USER_ID_HEADER, 1L)
                        .param("state", state.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].item.id").value(10));

        verify(bookingService).findAllByOwnerId(1L, state);
    }

    @Test
    void findAllByOwnerIdShouldUseAllStateByDefault()
            throws Exception {

        when(bookingService.findAllByOwnerId(
                1L, BookingState.ALL))
                .thenReturn(List.of(bookingDto));

        mockMvc.perform(get("/bookings/owner")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        verify(bookingService).findAllByOwnerId(
                1L, BookingState.ALL);
    }

    @Test
    void findAllByOwnerIdShouldReturnEmptyArray()
            throws Exception {

        when(bookingService.findAllByOwnerId(
                1L, BookingState.ALL))
                .thenReturn(List.of());

        mockMvc.perform(get("/bookings/owner")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(bookingService).findAllByOwnerId(
                1L, BookingState.ALL);
    }

    @Test
    void findAllByOwnerIdShouldReturnNotFound()
            throws Exception {

        when(bookingService.findAllByOwnerId(
                1L, BookingState.ALL))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/bookings/owner")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(bookingService).findAllByOwnerId(
                1L, BookingState.ALL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/bookings", "/bookings/owner"})
    void findAllShouldReturnBadRequestForInvalidState(
            String path) throws Exception {

        mockMvc.perform(get(path)
                        .header(USER_ID_HEADER, 1L)
                        .param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(bookingService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/bookings", "/bookings/owner"})
    void findAllShouldReturnBadRequestWithoutUserHeader(
            String path) throws Exception {

        mockMvc.perform(get(path))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }
}