package ru.practicum.shareit.user.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserMapper;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.user.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private UserDto userDto;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Ivan");
        user.setEmail("ivan@example.com");

        userDto = new UserDto();
        userDto.setId(1L);
        userDto.setName("Ivan");
        userDto.setEmail("ivan@example.com");
    }

    @Test
    void createShouldReturnCreatedUser() {
        User newUser = new User();
        newUser.setId(100L);
        newUser.setName(userDto.getName());
        newUser.setEmail(userDto.getEmail());

        when(userRepository.findByEmail(userDto.getEmail()))
                .thenReturn(Optional.empty());
        when(userMapper.toUser(userDto))
                .thenReturn(newUser);
        when(userRepository.save(newUser))
                .thenAnswer(invocation -> {
                    User savedUser = invocation.getArgument(0);

                    assertNull(savedUser.getId());

                    savedUser.setId(1L);
                    return savedUser;
                });
        when(userMapper.toUserDto(newUser))
                .thenReturn(userDto);

        UserDto result = userService.create(userDto);

        assertSame(userDto, result);
        assertEquals(1L, result.getId());
        assertEquals("Ivan", result.getName());
        assertEquals("ivan@example.com", result.getEmail());

        verify(userRepository).save(newUser);
        verify(userMapper).toUserDto(newUser);
    }

    @Test
    void createShouldThrowWhenEmailAlreadyExists() {
        when(userRepository.findByEmail(userDto.getEmail()))
                .thenReturn(Optional.of(user));

        assertThrows(ConflictException.class,
                () -> userService.create(userDto));

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(userMapper);
    }

    @Test
    void updateShouldUpdateAllFields() {
        UserDto updateDto = new UserDto();
        updateDto.setName("Alex");
        updateDto.setEmail("alex@example.com");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail(updateDto.getEmail()))
                .thenReturn(Optional.empty());
        when(userMapper.toUserDto(user))
                .thenReturn(updateDto);

        UserDto result = userService.update(1L, updateDto);

        assertSame(updateDto, result);
        assertEquals("Alex", user.getName());
        assertEquals("alex@example.com", user.getEmail());
        assertEquals(1L, user.getId());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateShouldUpdateOnlyName() {
        UserDto updateDto = new UserDto();
        updateDto.setName("Alex");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userMapper.toUserDto(user))
                .thenReturn(userDto);

        UserDto result = userService.update(1L, updateDto);

        assertSame(userDto, result);
        assertEquals("Alex", user.getName());
        assertEquals("ivan@example.com", user.getEmail());

        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void updateShouldUpdateOnlyEmail() {
        UserDto updateDto = new UserDto();
        updateDto.setEmail("new@example.com");

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail(updateDto.getEmail()))
                .thenReturn(Optional.empty());
        when(userMapper.toUserDto(user))
                .thenReturn(userDto);

        UserDto result = userService.update(1L, updateDto);

        assertSame(userDto, result);
        assertEquals("Ivan", user.getName());
        assertEquals("new@example.com", user.getEmail());
    }

    @Test
    void updateShouldAllowOwnEmail() {
        UserDto updateDto = new UserDto();
        updateDto.setEmail(user.getEmail());

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));
        when(userMapper.toUserDto(user))
                .thenReturn(userDto);

        UserDto result = userService.update(1L, updateDto);

        assertSame(userDto, result);
        assertEquals("ivan@example.com", user.getEmail());

        verify(userMapper).toUserDto(user);
    }

    @Test
    void updateShouldThrowWhenEmailBelongsToAnotherUser() {
        User anotherUser = new User();
        anotherUser.setId(2L);
        anotherUser.setEmail("another@example.com");

        UserDto updateDto = new UserDto();
        updateDto.setEmail(anotherUser.getEmail());

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userRepository.findByEmail(updateDto.getEmail()))
                .thenReturn(Optional.of(anotherUser));

        assertThrows(ConflictException.class,
                () -> userService.update(1L, updateDto));

        assertEquals("ivan@example.com", user.getEmail());

        verifyNoInteractions(userMapper);
    }

    @Test
    void updateShouldKeepFieldsWhenAllFieldsAreNull() {
        UserDto updateDto = new UserDto();

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userMapper.toUserDto(user))
                .thenReturn(userDto);

        UserDto result = userService.update(1L, updateDto);

        assertSame(userDto, result);
        assertEquals("Ivan", user.getName());
        assertEquals("ivan@example.com", user.getEmail());

        verify(userRepository, never()).findByEmail(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> userService.update(1L, userDto));

        verify(userRepository, never()).findByEmail(anyString());
        verifyNoInteractions(userMapper);
    }

    @Test
    void findByIdShouldReturnUser() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(userMapper.toUserDto(user))
                .thenReturn(userDto);

        UserDto result = userService.findById(1L);

        assertSame(userDto, result);
        assertEquals(1L, result.getId());
        assertEquals("Ivan", result.getName());
        assertEquals("ivan@example.com", result.getEmail());

        verify(userRepository).findById(1L);
        verify(userMapper).toUserDto(user);
    }

    @Test
    void findByIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> userService.findById(1L));

        verifyNoInteractions(userMapper);
    }

    @Test
    void findAllShouldReturnUsers() {
        User secondUser = new User();
        secondUser.setId(2L);
        secondUser.setName("Alex");
        secondUser.setEmail("alex@example.com");

        UserDto secondDto = new UserDto();
        secondDto.setId(2L);
        secondDto.setName("Alex");
        secondDto.setEmail("alex@example.com");

        List<User> users = List.of(user, secondUser);
        List<UserDto> expected = List.of(userDto, secondDto);

        when(userRepository.findAll())
                .thenReturn(users);
        when(userMapper.toUserDtoList(users))
                .thenReturn(expected);

        List<UserDto> result = userService.findAll();

        assertEquals(2, result.size());
        assertEquals(expected, result);

        verify(userRepository).findAll();
        verify(userMapper).toUserDtoList(users);
    }

    @Test
    void findAllShouldReturnEmptyList() {
        when(userRepository.findAll())
                .thenReturn(List.of());
        when(userMapper.toUserDtoList(List.of()))
                .thenReturn(List.of());

        List<UserDto> result = userService.findAll();

        assertTrue(result.isEmpty());

        verify(userRepository).findAll();
        verify(userMapper).toUserDtoList(List.of());
    }

    @Test
    void deleteShouldDeleteExistingUser() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));

        userService.delete(1L);

        verify(userRepository).findById(1L);
        verify(userRepository).delete(user);
        verifyNoInteractions(userMapper);
    }

    @Test
    void deleteShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> userService.delete(1L));

        verify(userRepository, never()).delete(any(User.class));
        verifyNoInteractions(userMapper);
    }
}