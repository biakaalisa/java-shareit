package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.dto.UserDto;

import java.io.IOException;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JsonTest
class BookingDtoJsonTest {

    @Autowired
    private JacksonTester<BookingDto> json;

    private BookingDto dto;
    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        start = LocalDateTime.of(2027, 1, 10, 12, 30, 15);
        end = LocalDateTime.of(2027, 1, 12, 14, 45, 20);

        ItemDto item = new ItemDto();
        item.setId(10L);
        item.setName("Drill");
        item.setDescription("Electric tool");
        item.setAvailable(true);
        item.setRequestId(5L);

        UserDto booker = new UserDto();
        booker.setId(2L);
        booker.setName("Alex");
        booker.setEmail("alex@example.com");

        dto = new BookingDto();
        dto.setId(1L);
        dto.setStart(start);
        dto.setEnd(end);
        dto.setItem(item);
        dto.setBooker(booker);
        dto.setStatus(BookingStatus.WAITING);
    }

    @Test
    void shouldSerializeBookingId() throws Exception {
        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.id")
                .isEqualTo(1);
    }

    @Test
    void shouldSerializeDatesInIsoFormat() throws Exception {
        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.start")
                .isEqualTo("2027-01-10T12:30:15");

        assertThat(result).extractingJsonPathStringValue("$.end")
                .isEqualTo("2027-01-12T14:45:20");
    }

    @Test
    void shouldSerializeNestedItem() throws Exception {
        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.item.id")
                .isEqualTo(10);

        assertThat(result).extractingJsonPathStringValue("$.item.name")
                .isEqualTo("Drill");

        assertThat(result)
                .extractingJsonPathStringValue("$.item.description")
                .isEqualTo("Electric tool");

        assertThat(result)
                .extractingJsonPathBooleanValue("$.item.available")
                .isTrue();

        assertThat(result)
                .extractingJsonPathNumberValue("$.item.requestId")
                .isEqualTo(5);
    }

    @Test
    void shouldSerializeNestedBooker() throws Exception {
        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.booker.id")
                .isEqualTo(2);

        assertThat(result).extractingJsonPathStringValue("$.booker.name")
                .isEqualTo("Alex");

        assertThat(result).extractingJsonPathStringValue("$.booker.email")
                .isEqualTo("alex@example.com");
    }

    @ParameterizedTest
    @EnumSource(BookingStatus.class)
    void shouldSerializeBookingStatus(BookingStatus status)
            throws Exception {

        dto.setStatus(status);

        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).extractingJsonPathStringValue("$.status")
                .isEqualTo(status.name());
    }

    @Test
    void shouldDeserializeFullBookingDto() throws Exception {
        BookingDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"start\": \"2027-01-10T12:30:15\","
                + "\"end\": \"2027-01-12T14:45:20\","
                + "\"item\": {"
                + "\"id\": 10,"
                + "\"name\": \"Drill\","
                + "\"description\": \"Electric tool\","
                + "\"available\": true,"
                + "\"requestId\": 5"
                + "},"
                + "\"booker\": {"
                + "\"id\": 2,"
                + "\"name\": \"Alex\","
                + "\"email\": \"alex@example.com\""
                + "},"
                + "\"status\": \"APPROVED\""
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStart()).isEqualTo(start);
        assertThat(result.getEnd()).isEqualTo(end);
        assertThat(result.getStatus()).isEqualTo(BookingStatus.APPROVED);

        assertThat(result.getItem()).isNotNull();
        assertThat(result.getItem().getId()).isEqualTo(10L);
        assertThat(result.getItem().getName()).isEqualTo("Drill");
        assertThat(result.getItem().getDescription())
                .isEqualTo("Electric tool");
        assertThat(result.getItem().getAvailable()).isTrue();
        assertThat(result.getItem().getRequestId()).isEqualTo(5L);

        assertThat(result.getBooker()).isNotNull();
        assertThat(result.getBooker().getId()).isEqualTo(2L);
        assertThat(result.getBooker().getName()).isEqualTo("Alex");
        assertThat(result.getBooker().getEmail())
                .isEqualTo("alex@example.com");
    }

    @ParameterizedTest
    @EnumSource(BookingStatus.class)
    void shouldDeserializeBookingStatus(BookingStatus status)
            throws Exception {

        BookingDto result = json.parseObject(
                "{\"status\": \"%s\"}".formatted(status.name()));

        assertThat(result.getStatus()).isEqualTo(status);
    }

    @Test
    void shouldRejectUnknownBookingStatus() {
        assertThatThrownBy(() -> json.parseObject(
                "{\"status\": \"UNKNOWN\"}"))
                .isInstanceOf(IOException.class);
    }

    @Test
    void shouldSerializeNullNestedObjects() throws Exception {
        dto.setItem(null);
        dto.setBooker(null);

        JsonContent<BookingDto> result = json.write(dto);

        assertThat(result).hasJsonPath("$.item");
        assertThat(result).hasJsonPath("$.booker");

        assertThat(result).extractingJsonPathValue("$.item")
                .isNull();

        assertThat(result).extractingJsonPathValue("$.booker")
                .isNull();
    }
}