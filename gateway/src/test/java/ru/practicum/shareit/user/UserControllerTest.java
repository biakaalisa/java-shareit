package ru.practicum.shareit.user;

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
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.dto.UserUpdateDto;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

@WebMvcTest(UserController.class)
class UserControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserClient client;

    @Test
    void createShouldForwardUser() throws Exception {
        when(client.create(any(UserDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ivan\",\"email\":\"ivan@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<UserDto> captor = ArgumentCaptor.forClass(UserDto.class);
        verify(client).create(captor.capture());
        assertEquals("Ivan", captor.getValue().getName());
        assertEquals("ivan@example.com", captor.getValue().getEmail());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"name\":\"\",\"email\":\"a@b.com\"}",
            "{\"name\":\"   \",\"email\":\"a@b.com\"}",
            "{\"email\":\"a@b.com\"}",
            "{\"name\":\"Ivan\"}",
            "{\"name\":\"Ivan\",\"email\":\"\"}",
            "{\"name\":\"Ivan\",\"email\":\"invalid\"}"
    })
    void createShouldRejectInvalidUser(String body) throws Exception {
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void updateShouldAcceptPartialUser() throws Exception {
        when(client.update(eq(1L), any(UserUpdateDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(patch("/users/1").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Alex\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<UserUpdateDto> captor = ArgumentCaptor.forClass(UserUpdateDto.class);
        verify(client).update(eq(1L), captor.capture());
        assertEquals("Alex", captor.getValue().getName());
        assertEquals(null, captor.getValue().getEmail());
    }

    @Test
    void updateShouldAcceptEmptyObject() throws Exception {
        when(client.update(eq(1L), any(UserUpdateDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(patch("/users/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).update(eq(1L), any(UserUpdateDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"\"}",
            "{\"name\":\"   \"}",
            "{\"email\":\"\"}",
            "{\"email\":\"   \"}",
            "{\"email\":\"invalid\"}"
    })
    void updateShouldRejectInvalidUser(String body) throws Exception {
        mockMvc.perform(patch("/users/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void findByIdShouldReturnUser() throws Exception {
        when(client.findById(1L)).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).findById(1L);
    }

    @Test
    void findAllShouldReturnUsers() throws Exception {
        when(client.findAll()).thenReturn(ResponseEntity.ok(List.of(Map.of("id", 1))));
        mockMvc.perform(get("/users"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAll();
    }

    @Test
    void deleteShouldForwardRequest() throws Exception {
        when(client.deleteById(1L)).thenReturn(ResponseEntity.ok().build());
        mockMvc.perform(delete("/users/1")).andExpect(status().isOk());
        verify(client).deleteById(1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getShouldRejectInvalidId(String id) throws Exception {
        mockMvc.perform(get("/users/{id}", id))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void deleteShouldRejectInvalidId(String id) throws Exception {
        mockMvc.perform(delete("/users/{id}", id))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void patchShouldRejectInvalidId(String id) throws Exception {
        mockMvc.perform(patch("/users/{id}", id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void unavailableShouldReturnError() throws Exception {
        when(client.findAll()).thenThrow(new ResourceAccessException("offline"));
        mockMvc.perform(get("/users")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void badGatewayShouldReturnError() throws Exception {
        when(client.findAll()).thenThrow(new RestClientException("failure"));
        mockMvc.perform(get("/users")).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void unexpectedShouldReturnError() throws Exception {
        when(client.findAll()).thenThrow(new IllegalStateException("failure"));
        mockMvc.perform(get("/users")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void shouldPreserveServerError() throws Exception {
        when(client.findById(1L)).thenReturn(ResponseEntity.status(404)
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("error", "Missing user")));
        mockMvc.perform(get("/users/1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Missing user"));
    }
}
