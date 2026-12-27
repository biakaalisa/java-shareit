package ru.practicum.shareit.item;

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
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemUpdateDto;
import ru.practicum.shareit.item.dto.CommentRequestDto;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

@WebMvcTest(ItemController.class)
class ItemControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemClient client;
    private static final String HEADER = "X-Sharer-User-Id";

    @Test
    void createShouldForwardItem() throws Exception {
        when(client.create(eq(1L), any(ItemDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(post("/items").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Drill\",\"description\":\"Tool\",\"available\":true,\"requestId\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<ItemDto> captor = ArgumentCaptor.forClass(ItemDto.class);
        verify(client).create(eq(1L), captor.capture());
        assertEquals("Drill", captor.getValue().getName());
        assertEquals("Tool", captor.getValue().getDescription());
        assertEquals(Boolean.TRUE, captor.getValue().getAvailable());
        assertEquals(10L, captor.getValue().getRequestId());
    }

    @Test
    void createShouldAcceptNoRequestId() throws Exception {
        when(client.create(eq(1L), any(ItemDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(post("/items").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Drill\",\"description\":\"Tool\",\"available\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).create(eq(1L), any(ItemDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"name\":\"\",\"description\":\"Tool\",\"available\":true}",
            "{\"name\":\"   \",\"description\":\"Tool\",\"available\":true}",
            "{\"name\":\"Drill\",\"description\":\"\",\"available\":true}",
            "{\"name\":\"Drill\",\"description\":\"   \",\"available\":true}",
            "{\"name\":\"Drill\",\"description\":\"Tool\"}",
            "{\"name\":\"Drill\",\"description\":\"Tool\",\"available\":true,\"requestId\":0}",
            "{\"name\":\"Drill\",\"description\":\"Tool\",\"available\":true,\"requestId\":-1}"
    })
    void createShouldRejectInvalidItem(String body) throws Exception {
        mockMvc.perform(post("/items").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void updateShouldAcceptPartialItem() throws Exception {
        when(client.update(eq(1L), eq(1L), any(ItemUpdateDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(patch("/items/1").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<ItemUpdateDto> captor = ArgumentCaptor.forClass(ItemUpdateDto.class);
        verify(client).update(eq(1L), eq(1L), captor.capture());
        assertEquals(Boolean.FALSE, captor.getValue().getAvailable());
        assertEquals(null, captor.getValue().getName());
    }

    @Test
    void updateShouldAcceptEmptyObject() throws Exception {
        when(client.update(eq(1L), eq(1L), any(ItemUpdateDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(patch("/items/1").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).update(eq(1L), eq(1L), any(ItemUpdateDto.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"\"}",
            "{\"name\":\"   \"}",
            "{\"description\":\"\"}",
            "{\"description\":\"   \"}"
    })
    void updateShouldRejectBlankFields(String body) throws Exception {
        mockMvc.perform(patch("/items/1").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void findByIdShouldReturnItem() throws Exception {
        when(client.findById(1L, 1L)).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(get("/items/1").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(client).findById(1L, 1L);
    }

    @Test
    void findOwnerItems() throws Exception {
        when(client.findAllByOwnerId(1L)).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/items").header(HEADER, 1L))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAllByOwnerId(1L);
    }

    @Test
    void findAllItems() throws Exception {
        when(client.findAll()).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/items/all"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).findAll();
    }

    @Test
    void searchShouldForwardText() throws Exception {
        when(client.search("drill")).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/items/search").param("text", "drill"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).search("drill");
    }

    @Test
    void searchShouldAcceptEmptyText() throws Exception {
        when(client.search("")).thenReturn(ResponseEntity.ok(List.of()));
        mockMvc.perform(get("/items/search").param("text", ""))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        verify(client).search("");
    }

    @Test
    void searchShouldRequireText() throws Exception {
        mockMvc.perform(get("/items/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createCommentShouldForwardText() throws Exception {
        when(client.createComment(eq(1L), eq(1L), any(CommentRequestDto.class))).thenReturn(ResponseEntity.ok(Map.of("id", 1)));
        mockMvc.perform(post("/items/1/comment").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Great tool\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        ArgumentCaptor<CommentRequestDto> captor = ArgumentCaptor.forClass(CommentRequestDto.class);
        verify(client).createComment(eq(1L), eq(1L), captor.capture());
        assertEquals("Great tool", captor.getValue().getText());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"text\":null}",
            "{\"text\":\"\"}",
            "{\"text\":\"   \"}"
    })
    void commentShouldRejectBlankText(String body) throws Exception {
        mockMvc.perform(post("/items/1/comment").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint1ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/items").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint1ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/items"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void getEndpoint2ShouldRejectInvalidHeader(String userId) throws Exception {
        mockMvc.perform(get("/items/1").header(HEADER, userId))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void getEndpoint2ShouldRequireHeader() throws Exception {
        mockMvc.perform(get("/items/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc"})
    void findByIdShouldRejectInvalidId(String id) throws Exception {
        mockMvc.perform(get("/items/{id}", id).header(HEADER, 1L))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client);
    }

    @Test
    void shouldPreserveServerNotFound() throws Exception {
        when(client.findById(1L, 1L)).thenReturn(ResponseEntity.status(404)
                .contentType(MediaType.APPLICATION_JSON).body(Map.of("error", "Not found")));
        mockMvc.perform(get("/items/1").header(HEADER, 1L))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("Not found"));
    }

    @Test
    void createShouldRequireBody() throws Exception {
        mockMvc.perform(post("/items").header(HEADER, 1L).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }

    @Test
    void createShouldRequireHeader() throws Exception {
        mockMvc.perform(post("/items").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
        verifyNoInteractions(client);
    }
}
