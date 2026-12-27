package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;

import java.io.IOException;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JsonTest
class BookingRequestDtoJsonTest {

    @Autowired
    private JacksonTester<BookingRequestDto> json;

    private BookingRequestDto dto;
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        start = LocalDateTime.of(2027, 1, 10, 12, 30, 15);
        end = LocalDateTime.of(2027, 1, 12, 14, 45, 20);

        dto = new BookingRequestDto();
        dto.setItemId(10L);
        dto.setStart(start);
        dto.setEnd(end);
    }

    @Test
    void shouldSerializeBookingRequestDto() throws Exception {
        JsonContent<BookingRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.itemId")
                .isEqualTo(10);

        assertThat(result).hasJsonPath("$.start");
        assertThat(result).hasJsonPath("$.end");
    }

    @Test
    void shouldSerializeDatesInIsoFormat() throws Exception {
        JsonContent<BookingRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.start")
                .isEqualTo("2027-01-10T12:30:15");

        assertThat(result).extractingJsonPathStringValue("$.end")
                .isEqualTo("2027-01-12T14:45:20");
    }

    @Test
    void shouldNotSerializeValidationProperty() throws Exception {
        JsonContent<BookingRequestDto> result = json.write(dto);

        assertThat(result).doesNotHaveJsonPath("$.dateRangeValid");
    }

    @Test
    void shouldDeserializeFullDto() throws Exception {
        BookingRequestDto result = json.parseObject("{"
                + "\"itemId\": 10,"
                + "\"start\": \"2027-01-10T12:30:15\","
                + "\"end\": \"2027-01-12T14:45:20\""
                + "}");

        assertThat(result.getItemId()).isEqualTo(10L);
        assertThat(result.getStart()).isEqualTo(start);
        assertThat(result.getEnd()).isEqualTo(end);
    }

    @Test
    void shouldDeserializeWithoutItemId() throws Exception {
        BookingRequestDto result = json.parseObject("{"
                + "\"start\": \"2027-01-10T12:30:15\","
                + "\"end\": \"2027-01-12T14:45:20\""
                + "}");

        assertThat(result.getItemId()).isNull();
        assertThat(result.getStart()).isEqualTo(start);
        assertThat(result.getEnd()).isEqualTo(end);
    }

    @Test
    void shouldDeserializeWithoutStart() throws Exception {
        BookingRequestDto result = json.parseObject("{"
                + "\"itemId\": 10,"
                + "\"end\": \"2027-01-12T14:45:20\""
                + "}");

        assertThat(result.getItemId()).isEqualTo(10L);
        assertThat(result.getStart()).isNull();
        assertThat(result.getEnd()).isEqualTo(end);
    }

    @Test
    void shouldDeserializeWithoutEnd() throws Exception {
        BookingRequestDto result = json.parseObject("{"
                + "\"itemId\": 10,"
                + "\"start\": \"2027-01-10T12:30:15\""
                + "}");

        assertThat(result.getItemId()).isEqualTo(10L);
        assertThat(result.getStart()).isEqualTo(start);
        assertThat(result.getEnd()).isNull();
    }

    @Test
    void shouldDeserializeEmptyObject() throws Exception {
        BookingRequestDto result = json.parseObject("{}");

        assertThat(result.getItemId()).isNull();
        assertThat(result.getStart()).isNull();
        assertThat(result.getEnd()).isNull();
    }

    @Test
    void shouldDeserializeExplicitNullValues() throws Exception {
        BookingRequestDto result = json.parseObject("{"
                + "\"itemId\": null,"
                + "\"start\": null,"
                + "\"end\": null"
                + "}");

        assertThat(result.getItemId()).isNull();
        assertThat(result.getStart()).isNull();
        assertThat(result.getEnd()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "invalid-date",
            "10.01.2027",
            "2027-01-10",
            "2027-13-10T12:30:15",
            "2027-01-10T25:30:15"
    })
    void shouldRejectInvalidDateFormat(String invalidDate) {
        String content = ("{"
                + "\"itemId\": 10,"
                + "\"start\": \"%s\","
                + "\"end\": \"2027-01-12T14:45:20\""
                + "}").formatted(invalidDate);

        assertThatThrownBy(() -> json.parseObject(content))
                .isInstanceOf(IOException.class);
    }
}