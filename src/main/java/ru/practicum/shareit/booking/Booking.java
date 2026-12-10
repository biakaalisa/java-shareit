package ru.practicum.shareit.booking;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;

import java.time.LocalDateTime;

@Getter
@Setter
public class Booking {
    private Long id;

    @NotBlank
    private LocalDateTime start;

    @NotBlank
    private LocalDateTime end;

    @NotBlank
    private Item item;

    @NotBlank
    private User booker;

    @NotBlank
    private BookingStatus status;
}
