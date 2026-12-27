package ru.practicum.shareit.user.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserUpdateDto {
    private String name;

    @Email
    private String email;

    @JsonIgnore
    @AssertTrue(message = "Имя не должно быть пустым")
    public boolean isNameValid() {
        return name == null || !name.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message = "Email не должен быть пустым")
    public boolean isEmailValid() {
        return email == null || !email.isBlank();
    }
}