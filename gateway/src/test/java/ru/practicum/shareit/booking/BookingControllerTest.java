package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@WebMvcTest(BookingController.class)
class BookingControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingClient client;
    private static final String HEADER = "X-Sharer-User-Id";

    private String bookingBody(Long itemId, LocalDateTime start, LocalDateTime end) {
        return "{\"itemId\":" + itemId + ",\"start\":" + dateJson(start)
                + ",\"end\":" + dateJson(end) + "}";
    }

    private String dateJson(LocalDateTime date) {
        return date == null ? "null" : "\"" + date + "\"";
    }

    @Test
    void createShouldForwardBooking() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        LocalDateTime end = start.plusDays(1);
        when(client.create(eq(1L), any(BookingRequestDto.class)))
                .thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(10L, start, end)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<BookingRequestDto> captor = ArgumentCaptor.forClass(BookingRequestDto.class);
        verify(client).create(eq(1L), captor.capture());
        assertEquals(10L, captor.getValue().getItemId());
        assertEquals(start, captor.getValue().getStart());
        assertEquals(end, captor.getValue().getEnd());
    }

    @Test
    void createShouldRejectMissingItem() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(null, future, future.plusDays(1))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectZeroItem() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(0L, future, future.plusDays(1))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectNegativeItem() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(-1L, future, future.plusDays(1))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectMissingStart() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(1L, null, future)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectMissingEnd() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(1L, future, null)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectPastStart() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        LocalDateTime past = LocalDateTime.now().minusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(1L, past, future)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectPastEnd() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        LocalDateTime past = LocalDateTime.now().minusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(1L, past.minusDays(1), past)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectEqualDates() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(1L, future, future)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRejectReversedDates() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(2);
        mockMvc.perform(post("/bookings").header(HEADER, 1L)
                .contentType(MediaType.APPLICATION_JSON).content(bookingBody(1L, future.plusDays(1), future)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void approveShouldForwardDecision(boolean approved) throws Exception {
        when(client.approve(1L, 1L, approved)).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(patch("/bookings/1").header(HEADER, 1L)
                .param("approved", String.valueOf(approved))).andExpect(status().isOk());
        verify(client).approve(1L, 1L, approved);
    }

    @Test
    void approveShouldRequireDecision() throws Exception {
        mockMvc.perform(patch("/bookings/1").header(HEADER, 1L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void approveShouldRejectInvalidDecision() throws Exception {
        mockMvc.perform(patch("/bookings/1").header(HEADER, 1L).param("approved", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void findByIdShouldReturnBooking() throws Exception {
        when(client.findById(1L, 1L)).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(get("/bookings/1").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).findById(1L, 1L);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByBookerIdShouldAcceptStates(BookingState state) throws Exception {
        when(client.findAllByBookerId(1L, state)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/bookings").header(HEADER, 1L).param("state", state.name()))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByBookerId(1L, state);
    }

    @Test
    void findAllByBookerIdShouldDefaultToAll() throws Exception {
        when(client.findAllByBookerId(1L, BookingState.ALL)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/bookings").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByBookerId(1L, BookingState.ALL);
    }

    @Test
    void findAllByBookerIdShouldRejectUnknownState() throws Exception {
        mockMvc.perform(get("/bookings").header(HEADER, 1L).param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void findAllByOwnerIdShouldAcceptStates(BookingState state) throws Exception {
        when(client.findAllByOwnerId(1L, state)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/bookings/owner").header(HEADER, 1L).param("state", state.name()))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByOwnerId(1L, state);
    }

    @Test
    void findAllByOwnerIdShouldDefaultToAll() throws Exception {
        when(client.findAllByOwnerId(1L, BookingState.ALL)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/bookings/owner").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByOwnerId(1L, BookingState.ALL);
    }

    @Test
    void findAllByOwnerIdShouldRejectUnknownState() throws Exception {
        mockMvc.perform(get("/bookings/owner").header(HEADER, 1L).param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint1ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/bookings").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint1ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/bookings"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint2ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/bookings/owner").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint2ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/bookings/owner"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint3ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/bookings/1").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint3ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/bookings/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void findByIdShouldRejectInvalidId(String id) throws Exception {
        mockMvc.perform(get("/bookings/{id}", id).header(HEADER, 1L))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void shouldPreserveServerNotFound() throws Exception {
        when(client.findById(1L, 1L)).thenReturn(ResponseEntity.status(404)
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("error", "Not found")));
        mockMvc.perform(get("/bookings/1").header(HEADER, 1L))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Not found"));
    }

    @Test
    void createShouldRequireBody() throws Exception {
        mockMvc.perform(post("/bookings").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRequireHeader() throws Exception {
        mockMvc.perform(post("/bookings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }
}
