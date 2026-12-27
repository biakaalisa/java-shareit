package ru.practicum.shareit.request;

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
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import java.util.List;
import java.util.Map;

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

@WebMvcTest(ItemRequestController.class)
class ItemRequestControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemRequestClient client;
    private static final String HEADER = "X-Sharer-User-Id";

    @Test
    void createShouldForwardDescription() throws Exception {
        when(client.create(eq(1L), any(ItemRequestCreateDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(post("/requests").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content("{\"description\":\"Need a drill\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<ItemRequestCreateDto> captor = ArgumentCaptor.forClass(ItemRequestCreateDto.class);
        verify(client).create(eq(1L), captor.capture());
        assertEquals("Need a drill", captor.getValue().getDescription());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"description\":null}",
            "{\"description\":\"\"}",
            "{\"description\":\"   \"}"
    })
    void createShouldRejectBlankDescription(String body) throws Exception {
        mockMvc.perform(post("/requests").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void findOwnRequests() throws Exception {
        when(client.findAllByRequestorId(1L)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/requests").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByRequestorId(1L);
    }

    @Test
    void findOtherRequests() throws Exception {
        when(client.findAllByOtherRequestors(1L)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/requests/all").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByOtherRequestors(1L);
    }

    @Test
    void findByIdShouldReturnRequest() throws Exception {
        when(client.findById(1L, 1L)).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(get("/requests/1").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).findById(1L, 1L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint1ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/requests").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint1ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/requests"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint2ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/requests/all").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint2ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/requests/all"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint3ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/requests/1").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint3ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/requests/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void findByIdShouldRejectInvalidId(String id) throws Exception {
        mockMvc.perform(get("/requests/{id}", id).header(HEADER, 1L))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void shouldPreserveServerNotFound() throws Exception {
        when(client.findById(1L, 1L)).thenReturn(ResponseEntity.status(404)
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("error", "Not found")));
        mockMvc.perform(get("/requests/1").header(HEADER, 1L))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Not found"));
    }

    @Test
    void createShouldRequireBody() throws Exception {
        mockMvc.perform(post("/requests").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRequireHeader() throws Exception {
        mockMvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }
}
