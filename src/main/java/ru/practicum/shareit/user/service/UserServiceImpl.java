package ru.practicum.shareit.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserMapper;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public UserDto create(UserDto userDto) {
        validateUniqueEmail(userDto.getEmail(), null);

        User user = userMapper.toUser(userDto);
        user.setId(null);

        return userMapper.toUserDto(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserDto update(Long userId, UserDto userDto) {
        User user = getUserOrThrow(userId);

        String name = userDto.getName();
        String email = userDto.getEmail();

        boolean validEmail = email != null
                && !email.isBlank()
                && email.matches("^[^\\s@]+@[^\\s@]+$");

        if (validEmail) {
            validateUniqueEmail(email, userId);
        }

        if (name != null && !name.isBlank()) {
            user.setName(name);
        }

        if (validEmail) {
            user.setEmail(email);
        }

        return userMapper.toUserDto(user);
    }

    @Override
    public UserDto findById(Long userId) {
        return userMapper.toUserDto(getUserOrThrow(userId));
    }

    @Override
    public List<UserDto> findAll() {
        return userMapper.toUserDtoList(userRepository.findAll());
    }

    @Override
    @Transactional
    public void delete(Long userId) {
        User user = getUserOrThrow(userId);
        userRepository.delete(user);
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с ID " + userId + " не найден"));
    }

    private void validateUniqueEmail(String email, Long userId) {
        userRepository.findByEmail(email)
                .filter(existingUser -> !existingUser.getId().equals(userId))
                .ifPresent(existingUser -> {
                    throw new ConflictException(
                            "Пользователь с таким email уже существует");
                });
    }
}