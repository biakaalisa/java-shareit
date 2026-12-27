package ru.practicum.shareit.item.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;
import ru.practicum.shareit.booking.dto.BookingShortDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ItemWithBookingsDtoJsonTest {

    @Autowired
    private JacksonTester<ItemWithBookingsDto> json;

    private ItemWithBookingsDto dto;

    @BeforeEach
    void setUp() {
        dto = new ItemWithBookingsDto();
        dto.setId(1L);
        dto.setName("Drill");
        dto.setDescription("Electric tool");
        dto.setAvailable(true);
        dto.setRequestId(5L);

        dto.setLastBooking(createBooking(10L, 2L));
        dto.setNextBooking(createBooking(11L, 3L));

        dto.setComments(List.of(
                createComment(
                        1L,
                        "Great tool",
                        "Alex",
                        LocalDateTime.of(2026, 12, 20, 12, 30, 15)),
                createComment(
                        2L,
                        "Very useful",
                        "Max",
                        LocalDateTime.of(2026, 12, 21, 14, 45, 20))
        ));
    }

    @Test
    void shouldSerializeInheritedFields() throws Exception {
        JsonContent<ItemWithBookingsDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.id")
                .isEqualTo(1);

        assertThat(result).extractingJsonPathStringValue("$.name")
                .isEqualTo("Drill");

        assertThat(result).extractingJsonPathStringValue("$.description")
                .isEqualTo("Electric tool");

        assertThat(result).extractingJsonPathBooleanValue("$.available")
                .isTrue();

        assertThat(result).extractingJsonPathNumberValue("$.requestId")
                .isEqualTo(5);
    }

    @Test
    void shouldSerializeLastBooking() throws Exception {
        JsonContent<ItemWithBookingsDto> result = json.write(dto);

        assertThat(result)
                .extractingJsonPathNumberValue("$.lastBooking.id")
                .isEqualTo(10);

        assertThat(result)
                .extractingJsonPathNumberValue("$.lastBooking.bookerId")
                .isEqualTo(2);
    }

    @Test
    void shouldSerializeNextBooking() throws Exception {
        JsonContent<ItemWithBookingsDto> result = json.write(dto);

        assertThat(result)
                .extractingJsonPathNumberValue("$.nextBooking.id")
                .isEqualTo(11);

        assertThat(result)
                .extractingJsonPathNumberValue("$.nextBooking.bookerId")
                .isEqualTo(3);
    }

    @Test
    void shouldSerializeComments() throws Exception {
        JsonContent<ItemWithBookingsDto> result = json.write(dto);

        assertThat(result)
                .extractingJsonPathArrayValue("$.comments")
                .hasSize(2);

        assertThat(result)
                .extractingJsonPathNumberValue("$.comments[0].id")
                .isEqualTo(1);

        assertThat(result)
                .extractingJsonPathStringValue("$.comments[0].text")
                .isEqualTo("Great tool");

        assertThat(result)
                .extractingJsonPathStringValue("$.comments[0].authorName")
                .isEqualTo("Alex");

        assertThat(result)
                .extractingJsonPathStringValue("$.comments[0].created")
                .isEqualTo("2026-12-20T12:30:15");

        assertThat(result)
                .extractingJsonPathNumberValue("$.comments[1].id")
                .isEqualTo(2);

        assertThat(result)
                .extractingJsonPathStringValue("$.comments[1].text")
                .isEqualTo("Very useful");

        assertThat(result)
                .extractingJsonPathStringValue("$.comments[1].authorName")
                .isEqualTo("Max");

        assertThat(result)
                .extractingJsonPathStringValue("$.comments[1].created")
                .isEqualTo("2026-12-21T14:45:20");
    }

    @Test
    void shouldSerializeNullBookings() throws Exception {
        dto.setLastBooking(null);
        dto.setNextBooking(null);

        JsonContent<ItemWithBookingsDto> result = json.write(dto);

        assertThat(result).hasJsonPath("$.lastBooking");
        assertThat(result).hasJsonPath("$.nextBooking");

        assertThat(result).extractingJsonPathValue("$.lastBooking")
                .isNull();

        assertThat(result).extractingJsonPathValue("$.nextBooking")
                .isNull();
    }

    @Test
    void shouldSerializeEmptyComments() throws Exception {
        dto.setComments(List.of());

        JsonContent<ItemWithBookingsDto> result = json.write(dto);

        assertThat(result)
                .extractingJsonPathArrayValue("$.comments")
                .isEmpty();
    }

    @Test
    void shouldDeserializeFullDto() throws Exception {
        ItemWithBookingsDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"name\": \"Drill\","
                + "\"description\": \"Electric tool\","
                + "\"available\": true,"
                + "\"requestId\": 5,"
                + "\"lastBooking\": {"
                + "\"id\": 10,"
                + "\"bookerId\": 2"
                + "},"
                + "\"nextBooking\": {"
                + "\"id\": 11,"
                + "\"bookerId\": 3"
                + "},"
                + "\"comments\": [{"
                + "\"id\": 1,"
                + "\"text\": \"Great tool\","
                + "\"authorName\": \"Alex\","
                + "\"created\": \"2026-12-20T12:30:15\""
                + "}]"
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Drill");
        assertThat(result.getDescription()).isEqualTo("Electric tool");
        assertThat(result.getAvailable()).isTrue();
        assertThat(result.getRequestId()).isEqualTo(5L);

        assertThat(result.getLastBooking()).isNotNull();
        assertThat(result.getLastBooking().getId()).isEqualTo(10L);
        assertThat(result.getLastBooking().getBookerId()).isEqualTo(2L);

        assertThat(result.getNextBooking()).isNotNull();
        assertThat(result.getNextBooking().getId()).isEqualTo(11L);
        assertThat(result.getNextBooking().getBookerId()).isEqualTo(3L);

        assertThat(result.getComments()).hasSize(1);

        CommentDto comment = result.getComments().getFirst();

        assertThat(comment.getId()).isEqualTo(1L);
        assertThat(comment.getText()).isEqualTo("Great tool");
        assertThat(comment.getAuthorName()).isEqualTo("Alex");
        assertThat(comment.getCreated()).isEqualTo(
                LocalDateTime.of(2026, 12, 20, 12, 30, 15));
    }

    @Test
    void shouldDeserializeWithoutAdditionalFields() throws Exception {
        ItemWithBookingsDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"name\": \"Drill\","
                + "\"description\": \"Electric tool\","
                + "\"available\": true"
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Drill");
        assertThat(result.getDescription()).isEqualTo("Electric tool");
        assertThat(result.getAvailable()).isTrue();
        assertThat(result.getRequestId()).isNull();

        assertThat(result.getLastBooking()).isNull();
        assertThat(result.getNextBooking()).isNull();
        assertThat(result.getComments()).isEmpty();
    }

    @Test
    void shouldDeserializeNullBookingsAndEmptyComments()
            throws Exception {

        ItemWithBookingsDto result = json.parseObject("{"
                + "\"id\": 1,"
                + "\"lastBooking\": null,"
                + "\"nextBooking\": null,"
                + "\"comments\": []"
                + "}");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getLastBooking()).isNull();
        assertThat(result.getNextBooking()).isNull();
        assertThat(result.getComments()).isEmpty();
    }

    private BookingShortDto createBooking(Long id, Long bookerId) {
        BookingShortDto booking = new BookingShortDto();
        booking.setId(id);
        booking.setBookerId(bookerId);
        return booking;
    }

    private CommentDto createComment(
            Long id,
            String text,
            String authorName,
            LocalDateTime created) {

        CommentDto comment = new CommentDto();
        comment.setId(id);
        comment.setText(text);
        comment.setAuthorName(authorName);
        comment.setCreated(created);
        return comment;
    }
}