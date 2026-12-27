package ru.practicum.shareit.request.service;

import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.util.List;

public interface ItemRequestService {

    ItemRequestDto create(Long userId, ItemRequestCreateDto dto);

    List<ItemRequestDto> findAllByRequestorId(Long userId);

    List<ItemRequestDto> findAllByOtherRequestors(Long userId);

    ItemRequestDto findById(Long userId, Long requestId);
}