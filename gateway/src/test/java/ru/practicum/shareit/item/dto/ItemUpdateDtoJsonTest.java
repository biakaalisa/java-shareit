package ru.practicum.shareit.item.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ItemUpdateDtoJsonTest {

    @Autowired
    private JacksonTester<ItemUpdateDto> json;

    @Test
    void shouldSerializeItemUpdateDto() throws Exception {
        ItemUpdateDto dto = new ItemUpdateDto();
        dto.setName("Drill");
        dto.setDescription("Electric tool");
        dto.setAvailable(false);

        JsonContent<ItemUpdateDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.name")
                .isEqualTo("Drill");

        assertThat(result).extractingJsonPathStringValue("$.description")
                .isEqualTo("Electric tool");

        assertThat(result).extractingJsonPathBooleanValue("$.available")
                .isFalse();
    }

    @Test
    void shouldNotSerializeValidationProperties() throws Exception {
        ItemUpdateDto dto = new ItemUpdateDto();
        dto.setName("Drill");
        dto.setDescription("Electric tool");
        dto.setAvailable(true);

        JsonContent<ItemUpdateDto> result = json.write(dto);

        assertThat(result).doesNotHaveJsonPath("$.nameValid");
        assertThat(result).doesNotHaveJsonPath("$.descriptionValid");
    }

    @Test
    void shouldDeserializeFullDto() throws Exception {
        ItemUpdateDto dto = json.parseObject("{"
                + "\"name\": \"Drill\","
                + "\"description\": \"Electric tool\","
                + "\"available\": true"
                + "}");

        assertThat(dto.getName()).isEqualTo("Drill");
        assertThat(dto.getDescription()).isEqualTo("Electric tool");
        assertThat(dto.getAvailable()).isTrue();
    }

    @Test
    void shouldDeserializeNameOnly() throws Exception {
        ItemUpdateDto dto = json.parseObject("{"
                + "\"name\": \"Drill\""
                + "}");

        assertThat(dto.getName()).isEqualTo("Drill");
        assertThat(dto.getDescription()).isNull();
        assertThat(dto.getAvailable()).isNull();
    }

    @Test
    void shouldDeserializeDescriptionOnly() throws Exception {
        ItemUpdateDto dto = json.parseObject("{"
                + "\"description\": \"Electric tool\""
                + "}");

        assertThat(dto.getName()).isNull();
        assertThat(dto.getDescription()).isEqualTo("Electric tool");
        assertThat(dto.getAvailable()).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldDeserializeAvailableOnly(boolean available)
            throws Exception {

        ItemUpdateDto dto = json.parseObject(("{"
                + "\"available\": %s"
                + "}").formatted(available));

        assertThat(dto.getName()).isNull();
        assertThat(dto.getDescription()).isNull();
        assertThat(dto.getAvailable()).isEqualTo(available);
    }

    @Test
    void shouldDeserializeEmptyObject() throws Exception {
        ItemUpdateDto dto = json.parseObject("{}");

        assertThat(dto.getName()).isNull();
        assertThat(dto.getDescription()).isNull();
        assertThat(dto.getAvailable()).isNull();
    }

    @Test
    void shouldDeserializeExplicitNullValues() throws Exception {
        ItemUpdateDto dto = json.parseObject("{"
                + "\"name\": null,"
                + "\"description\": null,"
                + "\"available\": null"
                + "}");

        assertThat(dto.getName()).isNull();
        assertThat(dto.getDescription()).isNull();
        assertThat(dto.getAvailable()).isNull();
    }
}