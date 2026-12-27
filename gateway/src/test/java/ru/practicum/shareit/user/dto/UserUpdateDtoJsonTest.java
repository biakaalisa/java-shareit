package ru.practicum.shareit.user.dto;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class UserUpdateDtoJsonTest {

    @Autowired
    private JacksonTester<UserUpdateDto> json;

    @Test
    void shouldSerializeUserUpdateDto() throws Exception {
        UserUpdateDto dto = new UserUpdateDto();
        dto.setName("Ivan");
        dto.setEmail("ivan@example.com");

        JsonContent<UserUpdateDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.name")
                .isEqualTo("Ivan");

        assertThat(result).extractingJsonPathStringValue("$.email")
                .isEqualTo("ivan@example.com");
    }

    @Test
    void shouldNotSerializeValidationProperties() throws Exception {
        UserUpdateDto dto = new UserUpdateDto();
        dto.setName("Ivan");
        dto.setEmail("ivan@example.com");

        JsonContent<UserUpdateDto> result = json.write(dto);

        assertThat(result).doesNotHaveJsonPath("$.nameValid");
        assertThat(result).doesNotHaveJsonPath("$.emailValid");
    }

    @Test
    void shouldDeserializeFullDto() throws Exception {
        UserUpdateDto dto = json.parseObject("{"
                + "\"name\": \"Ivan\","
                + "\"email\": \"ivan@example.com\""
                + "}");

        assertThat(dto.getName()).isEqualTo("Ivan");
        assertThat(dto.getEmail()).isEqualTo("ivan@example.com");
    }

    @Test
    void shouldDeserializeNameOnly() throws Exception {
        UserUpdateDto dto = json.parseObject("{"
                + "\"name\": \"Ivan\""
                + "}");

        assertThat(dto.getName()).isEqualTo("Ivan");
        assertThat(dto.getEmail()).isNull();
    }

    @Test
    void shouldDeserializeEmailOnly() throws Exception {
        UserUpdateDto dto = json.parseObject("{"
                + "\"email\": \"ivan@example.com\""
                + "}");

        assertThat(dto.getName()).isNull();
        assertThat(dto.getEmail()).isEqualTo("ivan@example.com");
    }

    @Test
    void shouldDeserializeEmptyObject() throws Exception {
        UserUpdateDto dto = json.parseObject("{}");

        assertThat(dto.getName()).isNull();
        assertThat(dto.getEmail()).isNull();
    }

    @Test
    void shouldDeserializeExplicitNullValues() throws Exception {
        UserUpdateDto dto = json.parseObject("{"
                + "\"name\": null,"
                + "\"email\": null"
                + "}");

        assertThat(dto.getName()).isNull();
        assertThat(dto.getEmail()).isNull();
    }
}