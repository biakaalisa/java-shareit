package ru.practicum.shareit.request;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;

import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ItemRequestMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "requestor", ignore = true)
    @Mapping(target = "created", ignore = true)
    ItemRequest toItemRequest(ItemRequestCreateDto dto);

    @Mapping(source = "request.id", target = "id")
    @Mapping(source = "request.description", target = "description")
    @Mapping(source = "request.created", target = "created")
    @Mapping(source = "items", target = "items")
    ItemRequestDto toItemRequestDto(ItemRequest request, List<Item> items);

    @Mapping(source = "owner.id", target = "ownerId")
    ItemRequestResponseDto toItemRequestResponseDto(Item item);

    List<ItemRequestResponseDto> toItemRequestResponseDtoList(List<Item> items);
}