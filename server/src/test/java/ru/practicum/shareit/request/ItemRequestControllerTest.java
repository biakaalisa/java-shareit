package ru.practicum.shareit.request;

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
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;
import ru.practicum.shareit.request.service.ItemRequestService;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
class ItemRequestControllerTest {

    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemRequestService itemRequestService;

    private ItemRequestDto requestDto;
    private ItemRequestCreateDto createDto;
    private ItemRequestResponseDto firstItem;
    private ItemRequestResponseDto secondItem;
    private LocalDateTime created;

    @BeforeEach
    void setUp() {
        created = LocalDateTime.of(2026, 12, 20, 12, 30);

        requestDto = createRequestDto(
                1L, "Need a drill", created);

        createDto = new ItemRequestCreateDto();
        createDto.setDescription("Need a drill");

        firstItem = createResponseDto(
                10L, "Bosch Drill", 2L);

        secondItem = createResponseDto(
                11L, "Makita Drill", 3L);
    }

    @Test
    void createShouldReturnCreatedRequest() throws Exception {
        when(itemRequestService.create(
                eq(1L), any(ItemRequestCreateDto.class)))
                .thenReturn(requestDto);

        mockMvc.perform(post("/requests")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createDto)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description")
                        .value("Need a drill"))
                .andExpect(jsonPath("$.created")
                        .value("2026-12-20T12:30:00"))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0));

        ArgumentCaptor<ItemRequestCreateDto> captor =
                ArgumentCaptor.forClass(ItemRequestCreateDto.class);

        verify(itemRequestService).create(
                eq(1L), captor.capture());

        assertEquals("Need a drill",
                captor.getValue().getDescription());
    }

    @Test
    void createShouldReturnNotFoundWhenUserDoesNotExist()
            throws Exception {

        when(itemRequestService.create(
                eq(1L), any(ItemRequestCreateDto.class)))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(post("/requests")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(itemRequestService).create(
                eq(1L), any(ItemRequestCreateDto.class));
    }

    @Test
    void createShouldReturnBadRequestWithoutUserHeader()
            throws Exception {

        mockMvc.perform(post("/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemRequestService);
    }

    @Test
    void createShouldReturnBadRequestForInvalidUserHeader()
            throws Exception {

        mockMvc.perform(post("/requests")
                        .header(USER_ID_HEADER, "abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createDto)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestService);
    }

    @Test
    void createShouldReturnBadRequestWithoutBody()
            throws Exception {

        mockMvc.perform(post("/requests")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestService);
    }

    @Test
    void createShouldReturnBadRequestForMalformedJson()
            throws Exception {

        mockMvc.perform(post("/requests")
                        .header(USER_ID_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemRequestService);
    }

    @Test
    void findAllByRequestorIdShouldReturnOwnRequestsWithItems()
            throws Exception {

        requestDto.setItems(List.of(firstItem, secondItem));

        ItemRequestDto secondRequest = createRequestDto(
                2L, "Need a hammer", created.minusDays(1));

        when(itemRequestService.findAllByRequestorId(1L))
                .thenReturn(List.of(requestDto, secondRequest));

        mockMvc.perform(get("/requests")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].description")
                        .value("Need a drill"))
                .andExpect(jsonPath("$[0].created")
                        .value("2026-12-20T12:30:00"))
                .andExpect(jsonPath("$[0].items.length()").value(2))
                .andExpect(jsonPath("$[0].items[0].id").value(10))
                .andExpect(jsonPath("$[0].items[0].name")
                        .value("Bosch Drill"))
                .andExpect(jsonPath("$[0].items[0].ownerId")
                        .value(2))
                .andExpect(jsonPath("$[0].items[1].id").value(11))
                .andExpect(jsonPath("$[0].items[1].name")
                        .value("Makita Drill"))
                .andExpect(jsonPath("$[0].items[1].ownerId")
                        .value(3))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].description")
                        .value("Need a hammer"))
                .andExpect(jsonPath("$[1].items").isArray())
                .andExpect(jsonPath("$[1].items.length()").value(0));

        verify(itemRequestService).findAllByRequestorId(1L);
    }

    @Test
    void findAllByRequestorIdShouldReturnEmptyArray()
            throws Exception {

        when(itemRequestService.findAllByRequestorId(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/requests")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(itemRequestService).findAllByRequestorId(1L);
    }

    @Test
    void findAllByRequestorIdShouldReturnNotFound()
            throws Exception {

        when(itemRequestService.findAllByRequestorId(1L))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/requests")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(itemRequestService).findAllByRequestorId(1L);
    }

    @Test
    void findAllByOtherRequestorsShouldReturnRequestsWithItems()
            throws Exception {

        requestDto.setItems(List.of(firstItem));

        ItemRequestDto secondRequest = createRequestDto(
                2L, "Need a saw", created.minusDays(1));

        when(itemRequestService.findAllByOtherRequestors(3L))
                .thenReturn(List.of(requestDto, secondRequest));

        mockMvc.perform(get("/requests/all")
                        .header(USER_ID_HEADER, 3L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].description")
                        .value("Need a drill"))
                .andExpect(jsonPath("$[0].items.length()").value(1))
                .andExpect(jsonPath("$[0].items[0].id").value(10))
                .andExpect(jsonPath("$[0].items[0].name")
                        .value("Bosch Drill"))
                .andExpect(jsonPath("$[0].items[0].ownerId")
                        .value(2))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].description")
                        .value("Need a saw"))
                .andExpect(jsonPath("$[1].items.length()").value(0));

        verify(itemRequestService).findAllByOtherRequestors(3L);
    }

    @Test
    void findAllByOtherRequestorsShouldReturnEmptyArray()
            throws Exception {

        when(itemRequestService.findAllByOtherRequestors(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/requests/all")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(itemRequestService).findAllByOtherRequestors(1L);
    }

    @Test
    void findAllByOtherRequestorsShouldReturnNotFound()
            throws Exception {

        when(itemRequestService.findAllByOtherRequestors(1L))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/requests/all")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(itemRequestService).findAllByOtherRequestors(1L);
    }

    @Test
    void findByIdShouldReturnRequestWithItems()
            throws Exception {

        requestDto.setItems(List.of(firstItem, secondItem));

        when(itemRequestService.findById(3L, 1L))
                .thenReturn(requestDto);

        mockMvc.perform(get("/requests/{requestId}", 1L)
                        .header(USER_ID_HEADER, 3L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description")
                        .value("Need a drill"))
                .andExpect(jsonPath("$.created")
                        .value("2026-12-20T12:30:00"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(10))
                .andExpect(jsonPath("$.items[0].name")
                        .value("Bosch Drill"))
                .andExpect(jsonPath("$.items[0].ownerId").value(2))
                .andExpect(jsonPath("$.items[1].id").value(11))
                .andExpect(jsonPath("$.items[1].name")
                        .value("Makita Drill"))
                .andExpect(jsonPath("$.items[1].ownerId").value(3));

        verify(itemRequestService).findById(3L, 1L);
    }

    @Test
    void findByIdShouldReturnRequestWithoutItems()
            throws Exception {

        when(itemRequestService.findById(1L, 1L))
                .thenReturn(requestDto);

        mockMvc.perform(get("/requests/{requestId}", 1L)
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description")
                        .value("Need a drill"))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0));

        verify(itemRequestService).findById(1L, 1L);
    }

    @Test
    void findByIdShouldReturnNotFoundWhenRequestDoesNotExist()
            throws Exception {

        when(itemRequestService.findById(1L, 1L))
                .thenThrow(new NotFoundException(
                        "Запрос не найден"));

        mockMvc.perform(get("/requests/{requestId}", 1L)
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Запрос не найден"));

        verify(itemRequestService).findById(1L, 1L);
    }

    @Test
    void findByIdShouldReturnNotFoundWhenUserDoesNotExist()
            throws Exception {

        when(itemRequestService.findById(1L, 1L))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/requests/{requestId}", 1L)
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(itemRequestService).findById(1L, 1L);
    }

    @Test
    void findByIdShouldReturnBadRequestForInvalidRequestId()
            throws Exception {

        mockMvc.perform(get("/requests/{requestId}", "abc")
                        .header(USER_ID_HEADER, 1L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(itemRequestService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/requests",
            "/requests/all",
            "/requests/1"
    })
    void getShouldReturnBadRequestWithoutUserHeader(
            String path) throws Exception {

        mockMvc.perform(get(path))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/requests",
            "/requests/all",
            "/requests/1"
    })
    void getShouldReturnBadRequestForInvalidUserHeader(
            String path) throws Exception {

        mockMvc.perform(get(path)
                        .header(USER_ID_HEADER, "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestService);
    }

    private ItemRequestDto createRequestDto(
            Long id, String description, LocalDateTime created) {

        ItemRequestDto dto = new ItemRequestDto();
        dto.setId(id);
        dto.setDescription(description);
        dto.setCreated(created);
        return dto;
    }

    private ItemRequestResponseDto createResponseDto(
            Long id, String name, Long ownerId) {

        ItemRequestResponseDto dto = new ItemRequestResponseDto();
        dto.setId(id);
        dto.setName(name);
        dto.setOwnerId(ownerId);
        return dto;
    }
}