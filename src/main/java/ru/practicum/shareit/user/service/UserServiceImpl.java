package ru.practicum.shareit.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserMapper;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.storage.UserStorage;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserStorage userStorage;

    @Override
    public UserDto create(UserDto userDto) {
        if (userStorage.findByEmail(userDto.getEmail()).isPresent()) {
            throw new ConflictException("Пользователь с таким email уже существует");
        }

        User user = UserMapper.toUser(userDto);
        User savedUser = userStorage.create(user);

        return UserMapper.toUserDto(savedUser);
    }

    @Override
    public UserDto update(Long userId, UserDto userDto) {
        User user = getUserOrThrow(userId);

        String name = userDto.getName();
        String email = userDto.getEmail();

        boolean validEmail = email != null
                && !email.isBlank()
                && email.matches("^[^\\s@]+@[^\\s@]+$");

        if (validEmail) {
            userStorage.findByEmail(email)
                    .filter(existingUser -> !existingUser.getId().equals(userId))
                    .ifPresent(existingUser -> {
                        throw new ConflictException(
                                "Пользователь с таким email уже существует");
                    });
        }

        if (name != null && !name.isBlank()) {
            user.setName(name);
        }

        if (validEmail) {
            user.setEmail(email);
        }

        return UserMapper.toUserDto(userStorage.update(user));
    }

    @Override
    public UserDto findById(Long userId) {
        User user = getUserOrThrow(userId);
        return UserMapper.toUserDto(user);
    }

    @Override
    public List<UserDto> findAll() {
        return userStorage.findAll().stream()
                .map(UserMapper::toUserDto)
                .toList();
    }

    @Override
    public void delete(Long userId) {
        getUserOrThrow(userId);
        userStorage.delete(userId);
    }

    private User getUserOrThrow(Long userId) {
        return userStorage.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с ID " + userId + " не найден"));
    }
}