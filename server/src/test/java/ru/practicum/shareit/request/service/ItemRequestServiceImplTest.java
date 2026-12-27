package ru.practicum.shareit.request.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestMapper;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemRequestServiceImplTest {

    @Mock
    private ItemRequestRepository itemRequestRepository;

    @Mock
    private ItemRepository itemRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ItemRequestMapper itemRequestMapper;

    @InjectMocks
    private ItemRequestServiceImpl itemRequestService;

    private User user;
    private ItemRequest request;
    private ItemRequestCreateDto createDto;
    private ItemRequestDto requestDto;
    private Item item;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Ivan");
        user.setEmail("ivan@example.com");

        request = new ItemRequest();
        request.setId(1L);
        request.setDescription("Нужна дрель");
        request.setRequestor(user);
        request.setCreated(LocalDateTime.now());

        createDto = new ItemRequestCreateDto();
        createDto.setDescription("Нужна дрель");

        requestDto = new ItemRequestDto();
        requestDto.setId(1L);
        requestDto.setDescription(request.getDescription());
        requestDto.setCreated(request.getCreated());

        item = new Item();
        item.setId(1L);
        item.setName("Дрель");
        item.setDescription("Электрическая дрель");
        item.setAvailable(true);
        item.setRequest(request);
    }

    @Test
    void createShouldReturnCreatedRequest() {
        ItemRequest newRequest = new ItemRequest();
        newRequest.setDescription(createDto.getDescription());

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestMapper.toItemRequest(createDto))
                .thenReturn(newRequest);
        when(itemRequestRepository.save(newRequest))
                .thenReturn(request);
        when(itemRequestMapper.toItemRequestDto(request, List.of()))
                .thenReturn(requestDto);

        LocalDateTime before = LocalDateTime.now();

        ItemRequestDto result = itemRequestService.create(1L, createDto);

        LocalDateTime after = LocalDateTime.now();

        ArgumentCaptor<ItemRequest> captor =
                ArgumentCaptor.forClass(ItemRequest.class);

        verify(itemRequestRepository).save(captor.capture());

        ItemRequest capturedRequest = captor.getValue();

        assertSame(requestDto, result);
        assertEquals(1L, result.getId());
        assertEquals(user, capturedRequest.getRequestor());
        assertEquals(createDto.getDescription(),
                capturedRequest.getDescription());
        assertNotNull(capturedRequest.getCreated());
        assertFalse(capturedRequest.getCreated().isBefore(before));
        assertFalse(capturedRequest.getCreated().isAfter(after));

        verify(itemRequestMapper)
                .toItemRequestDto(request, List.of());
    }

    @Test
    void createShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemRequestService.create(1L, createDto));

        verifyNoInteractions(itemRequestRepository,
                itemRepository, itemRequestMapper);
    }

    @Test
    void findAllByRequestorIdShouldReturnRequestsWithItems() {
        ItemRequest secondRequest = new ItemRequest();
        secondRequest.setId(2L);
        secondRequest.setDescription("Нужен молоток");
        secondRequest.setRequestor(user);
        secondRequest.setCreated(request.getCreated().minusDays(1));

        ItemRequestDto secondDto = new ItemRequestDto();
        secondDto.setId(2L);
        secondDto.setDescription(secondRequest.getDescription());

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestRepository
                .findAllByRequestor_IdOrderByCreatedDesc(1L))
                .thenReturn(List.of(request, secondRequest));
        when(itemRepository
                .findAllByRequest_IdInOrderByIdAsc(List.of(1L, 2L)))
                .thenReturn(List.of(item));
        when(itemRequestMapper
                .toItemRequestDto(request, List.of(item)))
                .thenReturn(requestDto);
        when(itemRequestMapper
                .toItemRequestDto(secondRequest, List.of()))
                .thenReturn(secondDto);

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(1L);

        assertEquals(2, result.size());
        assertEquals(List.of(requestDto, secondDto), result);

        verify(itemRepository)
                .findAllByRequest_IdInOrderByIdAsc(List.of(1L, 2L));
        verify(itemRequestMapper)
                .toItemRequestDto(request, List.of(item));
        verify(itemRequestMapper)
                .toItemRequestDto(secondRequest, List.of());
    }

    @Test
    void findAllByRequestorIdShouldReturnEmptyList() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestRepository
                .findAllByRequestor_IdOrderByCreatedDesc(1L))
                .thenReturn(List.of());

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(1L);

        assertTrue(result.isEmpty());

        verifyNoInteractions(itemRepository, itemRequestMapper);
    }

    @Test
    void findAllByRequestorIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemRequestService.findAllByRequestorId(1L));

        verifyNoInteractions(itemRequestRepository,
                itemRepository, itemRequestMapper);
    }

    @Test
    void findAllByOtherRequestorsShouldReturnRequests() {
        User otherUser = new User();
        otherUser.setId(2L);

        request.setRequestor(otherUser);

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestRepository
                .findAllByRequestor_IdNotOrderByCreatedDesc(1L))
                .thenReturn(List.of(request));
        when(itemRepository
                .findAllByRequest_IdInOrderByIdAsc(List.of(1L)))
                .thenReturn(List.of(item));
        when(itemRequestMapper
                .toItemRequestDto(request, List.of(item)))
                .thenReturn(requestDto);

        List<ItemRequestDto> result =
                itemRequestService.findAllByOtherRequestors(1L);

        assertEquals(List.of(requestDto), result);

        verify(itemRequestRepository)
                .findAllByRequestor_IdNotOrderByCreatedDesc(1L);
        verify(itemRequestMapper)
                .toItemRequestDto(request, List.of(item));
    }

    @Test
    void findAllByOtherRequestorsShouldReturnEmptyList() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestRepository
                .findAllByRequestor_IdNotOrderByCreatedDesc(1L))
                .thenReturn(List.of());

        List<ItemRequestDto> result =
                itemRequestService.findAllByOtherRequestors(1L);

        assertTrue(result.isEmpty());

        verifyNoInteractions(itemRepository, itemRequestMapper);
    }

    @Test
    void findAllByOtherRequestorsShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemRequestService.findAllByOtherRequestors(1L));

        verifyNoInteractions(itemRequestRepository,
                itemRepository, itemRequestMapper);
    }

    @Test
    void findByIdShouldReturnRequestWithItems() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestRepository.findById(1L))
                .thenReturn(Optional.of(request));
        when(itemRepository.findAllByRequest_IdOrderByIdAsc(1L))
                .thenReturn(List.of(item));
        when(itemRequestMapper
                .toItemRequestDto(request, List.of(item)))
                .thenReturn(requestDto);

        ItemRequestDto result =
                itemRequestService.findById(1L, 1L);

        assertSame(requestDto, result);

        verify(itemRepository)
                .findAllByRequest_IdOrderByIdAsc(1L);
        verify(itemRequestMapper)
                .toItemRequestDto(request, List.of(item));
    }

    @Test
    void findByIdShouldThrowWhenRequestNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.of(user));
        when(itemRequestRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemRequestService.findById(1L, 1L));

        verifyNoInteractions(itemRepository, itemRequestMapper);
    }

    @Test
    void findByIdShouldThrowWhenUserNotFound() {
        when(userRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> itemRequestService.findById(1L, 1L));

        verifyNoInteractions(itemRequestRepository,
                itemRepository, itemRequestMapper);
    }
}