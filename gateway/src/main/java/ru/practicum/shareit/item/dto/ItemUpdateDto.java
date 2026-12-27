package ru.practicum.shareit.item.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ItemUpdateDto {
    private String name;
    private String description;
    private Boolean available;

    @JsonIgnore
    @AssertTrue(message = "Название не должно быть пустым")
    public boolean isNameValid() {
        return name == null || !name.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message = "Описание не должно быть пустым")
    public boolean isDescriptionValid() {
        return description == null || !description.isBlank();
    }
}