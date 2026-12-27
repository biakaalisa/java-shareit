package ru.practicum.shareit.request.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JsonTest
class ItemRequestDtoJsonTest {

    @Autowired
    private JacksonTester<ItemRequestDto> json;

    private ItemRequestDto dto;
    private LocalDateTime created;

    @BeforeEach
    void setUp() {
        created = LocalDateTime.of(2026, 12, 20, 12, 30, 15);

        dto = new ItemRequestDto();
        dto.setId(1L);
        dto.setDescription("Need a drill");
        dto.setCreated(created);

        dto.setItems(List.of(
                createResponse(10L, "Bosch Drill", 2L),
                createResponse(11L, "Makita Drill", 3L)
        ));
    }

    @Test
    void shouldSerializeBasicFields() throws Exception {
        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.id")
                .isEqualTo(1);

        assertThat(result).extractingJsonPathStringValue("$.description")
                .isEqualTo("Need a drill");
    }

    @Test
    void shouldSerializeCreatedInIsoFormat() throws Exception {
        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.created")
                .isEqualTo("2026-12-20T12:30:15");
    }

    @Test
    void shouldSerializeItemResponses() throws Exception {
        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathArrayValue("$.items")
                .hasSize(2);

        assertThat(result).extractingJsonPathNumberValue("$.items[0].id")
                .isEqualTo(10);

        assertThat(result).extractingJsonPathStringValue("$.items[0].name")
                .isEqualTo("Bosch Drill");

        assertThat(result)
                .extractingJsonPathNumberValue("$.items[0].ownerId")
                .isEqualTo(2);

        assertThat(result).extractingJsonPathNumberValue("$.items[1].id")
                .isEqualTo(11);

        assertThat(result).extractingJsonPathStringValue("$.items[1].name")
                .isEqualTo("Makita Drill");

        assertThat(result)
                .extractingJsonPathNumberValue("$.items[1].ownerId")
                .isEqualTo(3);
    }

    @Test
    void shouldSerializeEmptyItems() throws Exception {
        dto.setItems(List.of());

        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathArrayValue("$.items")
                .isEmpty();
    }

    @Test
    void shouldDeserializeFullDto() throws Exception {
        ItemRequestDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"description\": \"Need a drill\","
                + "\"created\": \"2026-12-20T12:30:15\","
                + "\"items\": ["
                + "{"
                + "\"id\": 10,"
                + "\"name\": \"Bosch Drill\","
                + "\"ownerId\": 2"
                + "},"
                + "{"
                + "\"id\": 11,"
                + "\"name\": \"Makita Drill\","
                + "\"ownerId\": 3"
                + "}"
                + "]"
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getDescription()).isEqualTo("Need a drill");
        assertThat(result.getCreated()).isEqualTo(created);
        assertThat(result.getItems()).hasSize(2);

        ItemRequestResponseDto firstItem = result.getItems().getFirst();

        assertThat(firstItem.getId()).isEqualTo(10L);
        assertThat(firstItem.getName()).isEqualTo("Bosch Drill");
        assertThat(firstItem.getOwnerId()).isEqualTo(2L);

        ItemRequestResponseDto secondItem = result.getItems().get(1);

        assertThat(secondItem.getId()).isEqualTo(11L);
        assertThat(secondItem.getName()).isEqualTo("Makita Drill");
        assertThat(secondItem.getOwnerId()).isEqualTo(3L);
    }

    @Test
    void shouldDeserializeWithoutItems() throws Exception {
        ItemRequestDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"description\": \"Need a drill\","
                + "\"created\": \"2026-12-20T12:30:15\""
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getDescription()).isEqualTo("Need a drill");
        assertThat(result.getCreated()).isEqualTo(created);
        assertThat(result.getItems()).isEmpty();
    }

    @Test
    void shouldDeserializeEmptyItems() throws Exception {
        ItemRequestDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"description\": \"Need a drill\","
                + "\"created\": \"2026-12-20T12:30:15\","
                + "\"items\": []"
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getDescription()).isEqualTo("Need a drill");
        assertThat(result.getCreated()).isEqualTo(created);
        assertThat(result.getItems()).isEmpty();
    }

    @Test
    void shouldRejectInvalidCreatedFormat() {
        assertThatThrownBy(() -> json.parseObject("{"
                + "\"id\": 1,"
                + "\"description\": \"Need a drill\","
                + "\"created\": \"invalid-date\""
                + "}"))
                .isInstanceOf(IOException.class);
    }

    private ItemRequestResponseDto createResponse(
            Long id, String name, Long ownerId) {

        ItemRequestResponseDto response = new ItemRequestResponseDto();
        response.setId(id);
        response.setName(name);
        response.setOwnerId(ownerId);
        return response;
    }
}