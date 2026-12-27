package ru.practicum.shareit.item.service;

import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.CommentRequestDto;

import java.util.List;

public interface ItemService {

    ItemDto create(Long userId, ItemDto itemDto);

    ItemDto update(Long userId, Long itemId, ItemDto itemDto);

    ItemWithBookingsDto findById(Long userId, Long itemId);

    List<ItemWithBookingsDto> findAllByOwnerId(Long userId);

    List<ItemDto> search(String text);

    List<ItemDto> findAll();

    CommentDto createComment(Long userId, Long itemId, CommentRequestDto commentDto);
}