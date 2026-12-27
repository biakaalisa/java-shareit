package ru.practicum.shareit.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.service.UserService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    private UserDto userDto;

    @BeforeEach
    void setUp() {
        userDto = createUserDto(
                1L, "Ivan", "ivan@example.com");
    }

    @Test
    void createShouldReturnCreatedUser() throws Exception {
        UserDto request = createUserDto(
                null, "Ivan", "ivan@example.com");

        when(userService.create(any(UserDto.class)))
                .thenReturn(userDto);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Ivan"))
                .andExpect(jsonPath("$.email")
                        .value("ivan@example.com"));

        ArgumentCaptor<UserDto> captor =
                ArgumentCaptor.forClass(UserDto.class);

        verify(userService).create(captor.capture());

        UserDto captured = captor.getValue();

        assertNull(captured.getId());
        assertEquals("Ivan", captured.getName());
        assertEquals("ivan@example.com", captured.getEmail());
    }

    @Test
    void createShouldReturnConflictWhenEmailExists()
            throws Exception {

        when(userService.create(any(UserDto.class)))
                .thenThrow(new ConflictException(
                        "Email уже используется"));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("Email уже используется"));

        verify(userService).create(any(UserDto.class));
    }

    @Test
    void createShouldReturnBadRequestForMalformedJson()
            throws Exception {

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(userService);
    }

    @Test
    void createShouldReturnBadRequestWithoutBody()
            throws Exception {

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(userService);
    }

    @Test
    void findByIdShouldReturnUser() throws Exception {
        when(userService.findById(1L))
                .thenReturn(userDto);

        mockMvc.perform(get("/users/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Ivan"))
                .andExpect(jsonPath("$.email")
                        .value("ivan@example.com"));

        verify(userService).findById(1L);
    }

    @Test
    void findByIdShouldReturnNotFound() throws Exception {
        when(userService.findById(1L))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(get("/users/{userId}", 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(userService).findById(1L);
    }

    @Test
    void findByIdShouldReturnBadRequestForInvalidId()
            throws Exception {

        mockMvc.perform(get("/users/{userId}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("Некорректные данные запроса"));

        verifyNoInteractions(userService);
    }

    @Test
    void findAllShouldReturnUsers() throws Exception {
        UserDto secondUser = createUserDto(
                2L, "Alex", "alex@example.com");

        when(userService.findAll())
                .thenReturn(List.of(userDto, secondUser));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Ivan"))
                .andExpect(jsonPath("$[0].email")
                        .value("ivan@example.com"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Alex"))
                .andExpect(jsonPath("$[1].email")
                        .value("alex@example.com"));

        verify(userService).findAll();
    }

    @Test
    void findAllShouldReturnEmptyArray() throws Exception {
        when(userService.findAll())
                .thenReturn(List.of());

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(userService).findAll();
    }

    @Test
    void updateShouldReturnUpdatedUser() throws Exception {
        UserDto request = createUserDto(
                null, "Alex", "alex@example.com");

        UserDto updatedUser = createUserDto(
                1L, "Alex", "alex@example.com");

        when(userService.update(eq(1L), any(UserDto.class)))
                .thenReturn(updatedUser);

        mockMvc.perform(patch("/users/{userId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email")
                        .value("alex@example.com"));

        ArgumentCaptor<UserDto> captor =
                ArgumentCaptor.forClass(UserDto.class);

        verify(userService).update(eq(1L), captor.capture());

        assertEquals("Alex", captor.getValue().getName());
        assertEquals("alex@example.com",
                captor.getValue().getEmail());
    }

    @Test
    void updateShouldAcceptPartialRequest() throws Exception {
        UserDto updatedUser = createUserDto(
                1L, "Alex", "ivan@example.com");

        when(userService.update(eq(1L), any(UserDto.class)))
                .thenReturn(updatedUser);

        mockMvc.perform(patch("/users/{userId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Alex\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alex"))
                .andExpect(jsonPath("$.email")
                        .value("ivan@example.com"));

        ArgumentCaptor<UserDto> captor =
                ArgumentCaptor.forClass(UserDto.class);

        verify(userService).update(eq(1L), captor.capture());

        assertEquals("Alex", captor.getValue().getName());
        assertNull(captor.getValue().getEmail());
    }

    @Test
    void updateShouldReturnNotFound() throws Exception {
        when(userService.update(eq(1L), any(UserDto.class)))
                .thenThrow(new NotFoundException(
                        "Пользователь не найден"));

        mockMvc.perform(patch("/users/{userId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(userService).update(eq(1L), any(UserDto.class));
    }

    @Test
    void updateShouldReturnConflictWhenEmailExists()
            throws Exception {

        when(userService.update(eq(1L), any(UserDto.class)))
                .thenThrow(new ConflictException(
                        "Email уже используется"));

        mockMvc.perform(patch("/users/{userId}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("Email уже используется"));

        verify(userService).update(eq(1L), any(UserDto.class));
    }

    @Test
    void deleteShouldReturnOk() throws Exception {
        mockMvc.perform(delete("/users/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(userService).delete(1L);
    }

    @Test
    void deleteShouldReturnNotFound() throws Exception {
        doThrow(new NotFoundException(
                "Пользователь не найден"))
                .when(userService).delete(1L);

        mockMvc.perform(delete("/users/{userId}", 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("Пользователь не найден"));

        verify(userService).delete(1L);
    }

    @Test
    void findAllShouldReturnInternalServerError()
            throws Exception {

        when(userService.findAll())
                .thenThrow(new RuntimeException(
                        "Database connection failed"));

        mockMvc.perform(get("/users"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error")
                        .value("Внутренняя ошибка сервера"));

        verify(userService).findAll();
    }

    private UserDto createUserDto(
            Long id, String name, String email) {

        UserDto dto = new UserDto();
        dto.setId(id);
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }
}