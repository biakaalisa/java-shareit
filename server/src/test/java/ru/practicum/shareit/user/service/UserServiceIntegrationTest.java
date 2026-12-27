package ru.practicum.shareit.user.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.repository.UserRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createShouldSaveUserInDatabase() {
        UserDto dto = createUserDto("Ivan", "ivan@example.com");

        UserDto result = userService.create(dto);

        flushAndClear();

        assertNotNull(result.getId());

        User savedUser = userRepository.findById(result.getId())
                .orElseThrow();

        assertEquals(result.getId(), savedUser.getId());
        assertEquals("Ivan", savedUser.getName());
        assertEquals("ivan@example.com", savedUser.getEmail());
    }

    @Test
    void createShouldThrowWhenEmailAlreadyExists() {
        userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        flushAndClear();

        UserDto duplicate = createUserDto(
                "Alex", "ivan@example.com");

        assertThrows(ConflictException.class,
                () -> userService.create(duplicate));
    }

    @Test
    void updateShouldPersistAllChangedFields() {
        UserDto created = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        flushAndClear();

        UserDto updateDto = createUserDto(
                "Alex", "alex@example.com");

        UserDto result = userService.update(
                created.getId(), updateDto);

        flushAndClear();

        User updatedUser = userRepository
                .findById(created.getId())
                .orElseThrow();

        assertEquals(created.getId(), result.getId());
        assertEquals("Alex", result.getName());
        assertEquals("alex@example.com", result.getEmail());

        assertEquals("Alex", updatedUser.getName());
        assertEquals("alex@example.com", updatedUser.getEmail());
    }

    @Test
    void updateShouldPersistOnlyProvidedFields() {
        UserDto created = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        flushAndClear();

        UserDto updateDto = new UserDto();
        updateDto.setName("Alex");

        userService.update(created.getId(), updateDto);

        flushAndClear();

        User updatedUser = userRepository
                .findById(created.getId())
                .orElseThrow();

        assertEquals("Alex", updatedUser.getName());
        assertEquals("ivan@example.com", updatedUser.getEmail());
    }

    @Test
    void updateShouldAllowKeepingOwnEmail() {
        UserDto created = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        flushAndClear();

        UserDto updateDto = createUserDto(
                "Alex", "ivan@example.com");

        userService.update(created.getId(), updateDto);

        flushAndClear();

        User updatedUser = userRepository
                .findById(created.getId())
                .orElseThrow();

        assertEquals("Alex", updatedUser.getName());
        assertEquals("ivan@example.com", updatedUser.getEmail());
    }

    @Test
    void updateShouldThrowWhenEmailBelongsToAnotherUser() {
        UserDto firstUser = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        userService.create(
                createUserDto("Alex", "alex@example.com"));

        flushAndClear();

        UserDto updateDto = new UserDto();
        updateDto.setEmail("alex@example.com");

        assertThrows(ConflictException.class,
                () -> userService.update(
                        firstUser.getId(), updateDto));
    }

    @Test
    void findByIdShouldReturnPersistedUser() {
        UserDto created = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        flushAndClear();

        UserDto result = userService.findById(created.getId());

        assertEquals(created.getId(), result.getId());
        assertEquals("Ivan", result.getName());
        assertEquals("ivan@example.com", result.getEmail());
    }

    @Test
    void findAllShouldReturnPersistedUsers() {
        UserDto firstUser = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        UserDto secondUser = userService.create(
                createUserDto("Alex", "alex@example.com"));

        flushAndClear();

        List<UserDto> result = userService.findAll();

        assertEquals(2, result.size());

        List<Long> ids = result.stream()
                .map(UserDto::getId)
                .toList();

        assertTrue(ids.contains(firstUser.getId()));
        assertTrue(ids.contains(secondUser.getId()));
    }

    @Test
    void deleteShouldRemoveUserFromDatabase() {
        UserDto created = userService.create(
                createUserDto("Ivan", "ivan@example.com"));

        flushAndClear();

        assertTrue(userRepository.existsById(created.getId()));

        userService.delete(created.getId());

        flushAndClear();

        assertFalse(userRepository.existsById(created.getId()));
    }

    @Test
    void findByIdShouldThrowWhenUserNotFound() {
        assertThrows(NotFoundException.class,
                () -> userService.findById(Long.MAX_VALUE));
    }

    @Test
    void updateShouldThrowWhenUserNotFound() {
        UserDto updateDto = createUserDto(
                "Ivan", "ivan@example.com");

        assertThrows(NotFoundException.class,
                () -> userService.update(
                        Long.MAX_VALUE, updateDto));
    }

    @Test
    void deleteShouldThrowWhenUserNotFound() {
        assertThrows(NotFoundException.class,
                () -> userService.delete(Long.MAX_VALUE));
    }

    private UserDto createUserDto(String name, String email) {
        UserDto dto = new UserDto();
        dto.setName(name);
        dto.setEmail(email);
        return dto;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}