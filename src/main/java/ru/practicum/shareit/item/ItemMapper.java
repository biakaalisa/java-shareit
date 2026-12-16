package ru.practicum.shareit.item;

import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;

import java.util.List;

public class ItemMapper {

    public static ItemDto toItemDto(Item item) {
        ItemDto dto = new ItemDto();

        fillItemDto(item, dto);

        return dto;
    }

    public static Item toItem(ItemDto dto) {
        Item item = new Item();

        item.setId(dto.getId());
        item.setName(dto.getName());
        item.setDescription(dto.getDescription());
        item.setAvailable(dto.getAvailable());

        return item;
    }

    public static List<ItemDto> toItemDtoList(List<Item> items) {
        return items.stream()
                .map(ItemMapper::toItemDto)
                .toList();
    }

    public static ItemWithBookingsDto toItemWithBookingsDto(
            Item item,
            Booking lastBooking,
            Booking nextBooking,
            List<Comment> comments) {

        ItemWithBookingsDto dto = new ItemWithBookingsDto();

        fillItemDto(item, dto);

        dto.setLastBooking(BookingMapper.toBookingShortDto(lastBooking));
        dto.setNextBooking(BookingMapper.toBookingShortDto(nextBooking));
        dto.setComments(CommentMapper.toCommentDtoList(comments));

        return dto;
    }

    private static void fillItemDto(Item item, ItemDto dto) {
        dto.setId(item.getId());
        dto.setName(item.getName());
        dto.setDescription(item.getDescription());
        dto.setAvailable(item.getAvailable());
    }
}
