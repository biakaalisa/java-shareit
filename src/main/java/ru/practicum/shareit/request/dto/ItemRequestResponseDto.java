package ru.practicum.shareit.request.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ItemRequestResponseDto {

    private Long id;
    private String name;
    private Long ownerId;
}