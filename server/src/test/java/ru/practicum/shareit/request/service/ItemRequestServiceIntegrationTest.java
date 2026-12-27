package ru.practicum.shareit.request.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.Item;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.item.service.ItemService;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItemRequestServiceIntegrationTest {

    @Autowired
    private ItemRequestService itemRequestService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRequestRepository itemRequestRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User requestor;
    private User owner;
    private User anotherUser;
    private LocalDateTime now;

    @BeforeEach
    void setUp() {
        requestor = createUser("Ivan", "ivan@example.com");
        owner = createUser("Alex", "alex@example.com");
        anotherUser = createUser("Max", "max@example.com");

        now = LocalDateTime.now().withNano(0);
    }

    @Test
    void createShouldPersistRequest() {
        ItemRequestCreateDto dto =
                createRequestDto("Need a drill");

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        ItemRequestDto result = itemRequestService.create(
                requestor.getId(), dto);

        flushAndClear();

        assertNotNull(result.getId());

        ItemRequest savedRequest = itemRequestRepository
                .findById(result.getId())
                .orElseThrow();

        assertEquals("Need a drill",
                savedRequest.getDescription());
        assertEquals(requestor.getId(),
                savedRequest.getRequestor().getId());
        assertNotNull(savedRequest.getCreated());

        assertFalse(savedRequest.getCreated().isBefore(before));
        assertFalse(savedRequest.getCreated()
                .isAfter(LocalDateTime.now().plusSeconds(1)));

        assertEquals("Need a drill", result.getDescription());
        assertNotNull(result.getCreated());
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    void createShouldThrowWhenUserNotFound() {
        ItemRequestCreateDto dto =
                createRequestDto("Need a drill");

        assertThrows(NotFoundException.class,
                () -> itemRequestService.create(
                        Long.MAX_VALUE, dto));
    }

    @Test
    void findAllByRequestorIdShouldReturnOnlyOwnRequests() {
        ItemRequest firstRequest = createRequest(
                requestor, "Need a drill", now.minusDays(2));

        ItemRequest secondRequest = createRequest(
                requestor, "Need a hammer", now.minusDays(1));

        createRequest(
                anotherUser, "Need a saw", now);

        flushAndClear();

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(
                        requestor.getId());

        assertEquals(2, result.size());

        List<Long> ids = result.stream()
                .map(ItemRequestDto::getId)
                .toList();

        assertTrue(ids.contains(firstRequest.getId()));
        assertTrue(ids.contains(secondRequest.getId()));
    }

    @Test
    void findAllByRequestorIdShouldSortRequestsByCreatedDesc() {
        ItemRequest oldest = createRequest(
                requestor, "Old request", now.minusDays(3));

        ItemRequest newest = createRequest(
                requestor, "New request", now);

        ItemRequest middle = createRequest(
                requestor, "Middle request", now.minusDays(1));

        flushAndClear();

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(
                        requestor.getId());

        assertEquals(
                List.of(
                        newest.getId(),
                        middle.getId(),
                        oldest.getId()),
                result.stream()
                        .map(ItemRequestDto::getId)
                        .toList());
    }

    @Test
    void findAllByRequestorIdShouldGroupItemsByRequest() {
        ItemRequest firstRequest = createRequest(
                requestor, "Need a drill", now);

        ItemRequest secondRequest = createRequest(
                requestor, "Need a hammer", now.minusDays(1));

        ItemRequest thirdRequest = createRequest(
                requestor, "Need a saw", now.minusDays(2));

        Item firstItem = createItem(
                owner, firstRequest, "Bosch Drill");

        Item secondItem = createItem(
                anotherUser, firstRequest, "Makita Drill");

        Item thirdItem = createItem(
                owner, secondRequest, "Hammer");

        createItem(owner, null, "Unrelated item");

        flushAndClear();

        List<ItemRequestDto> result =
                itemRequestService.findAllByRequestorId(
                        requestor.getId());

        assertEquals(3, result.size());

        ItemRequestDto first = result.get(0);
        ItemRequestDto second = result.get(1);
        ItemRequestDto third = result.get(2);

        assertEquals(firstRequest.getId(), first.getId());
        assertEquals(2, first.getItems().size());

        assertEquals(
                List.of(firstItem.getId(), secondItem.getId()),
                first.getItems().stream()
                        .map(ItemRequestResponseDto::getId)
                        .toList());

        assertEquals("Bosch Drill",
                first.getItems().get(0).getName());
        assertEquals(owner.getId(),
                first.getItems().get(0).getOwnerId());

        assertEquals("Makita Drill",
                first.getItems().get(1).getName());
        assertEquals(anotherUser.getId(),
                first.getItems().get(1).getOwnerId());

        assertEquals(secondRequest.getId(), second.getId());
        assertEquals(1, second.getItems().size());
        assertEquals(thirdItem.getId(),
                second.getItems().getFirst().getId());

        assertEquals(thirdRequest.getId(), third.getId());
        assertTrue(third.getItems().isEmpty());
    }

    @Test
    void findAllByRequestorIdShouldReturnEmptyList() {
        createRequest(
                anotherUser, "Need a drill", now);

        flushAndClear();

        assertTrue(itemRequestService
                .findAllByRequestorId(requestor.getId())
                .isEmpty());
    }

    @Test
    void findAllByRequestorIdShouldThrowWhenUserNotFound() {
        assertThrows(NotFoundException.class,
                () -> itemRequestService.findAllByRequestorId(
                        Long.MAX_VALUE));
    }

    @Test
    void findAllByOtherRequestorsShouldExcludeOwnRequests() {
        createRequest(
                requestor, "Own request", now);

        ItemRequest oldest = createRequest(
                owner, "Old request", now.minusDays(3));

        ItemRequest newest = createRequest(
                anotherUser, "New request", now.minusDays(1));

        ItemRequest middle = createRequest(
                owner, "Middle request", now.minusDays(2));

        Item responseItem = createItem(
                requestor, newest, "Response item");

        flushAndClear();

        List<ItemRequestDto> result =
                itemRequestService.findAllByOtherRequestors(
                        requestor.getId());

        assertEquals(
                List.of(
                        newest.getId(),
                        middle.getId(),
                        oldest.getId()),
                result.stream()
                        .map(ItemRequestDto::getId)
                        .toList());

        assertEquals(1, result.getFirst().getItems().size());
        assertEquals(responseItem.getId(),
                result.getFirst().getItems().getFirst().getId());
        assertEquals(requestor.getId(),
                result.getFirst().getItems().getFirst().getOwnerId());
    }

    @Test
    void findAllByOtherRequestorsShouldReturnEmptyList() {
        createRequest(
                requestor, "Own request", now);

        flushAndClear();

        assertTrue(itemRequestService
                .findAllByOtherRequestors(requestor.getId())
                .isEmpty());
    }

    @Test
    void findAllByOtherRequestorsShouldThrowWhenUserNotFound() {
        assertThrows(NotFoundException.class,
                () -> itemRequestService.findAllByOtherRequestors(
                        Long.MAX_VALUE));
    }

    @Test
    void findByIdShouldReturnRequestWithItems() {
        ItemRequest request = createRequest(
                requestor, "Need a drill", now);

        Item firstItem = createItem(
                owner, request, "Bosch Drill");

        Item secondItem = createItem(
                anotherUser, request, "Makita Drill");

        flushAndClear();

        ItemRequestDto result = itemRequestService.findById(
                anotherUser.getId(), request.getId());

        assertEquals(request.getId(), result.getId());
        assertEquals("Need a drill", result.getDescription());
        assertEquals(now, result.getCreated());
        assertEquals(2, result.getItems().size());

        ItemRequestResponseDto first = result.getItems().get(0);
        ItemRequestResponseDto second = result.getItems().get(1);

        assertEquals(firstItem.getId(), first.getId());
        assertEquals("Bosch Drill", first.getName());
        assertEquals(owner.getId(), first.getOwnerId());

        assertEquals(secondItem.getId(), second.getId());
        assertEquals("Makita Drill", second.getName());
        assertEquals(anotherUser.getId(), second.getOwnerId());
    }

    @Test
    void findByIdShouldReturnRequestWithoutItems() {
        ItemRequest request = createRequest(
                requestor, "Need a drill", now);

        flushAndClear();

        ItemRequestDto result = itemRequestService.findById(
                requestor.getId(), request.getId());

        assertEquals(request.getId(), result.getId());
        assertEquals("Need a drill", result.getDescription());
        assertEquals(now, result.getCreated());
        assertNotNull(result.getItems());
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    void findByIdShouldThrowWhenRequestNotFound() {
        assertThrows(NotFoundException.class,
                () -> itemRequestService.findById(
                        requestor.getId(), Long.MAX_VALUE));
    }

    @Test
    void findByIdShouldThrowWhenUserNotFound() {
        ItemRequest request = createRequest(
                requestor, "Need a drill", now);

        flushAndClear();

        assertThrows(NotFoundException.class,
                () -> itemRequestService.findById(
                        Long.MAX_VALUE, request.getId()));
    }

    @Test
    void createdItemShouldAppearInRequestResponses() {
        ItemRequestCreateDto requestDto =
                createRequestDto("Need a drill");

        ItemRequestDto request = itemRequestService.create(
                requestor.getId(), requestDto);

        flushAndClear();

        ItemDto itemDto = new ItemDto();
        itemDto.setName("Bosch Drill");
        itemDto.setDescription("Electric drill");
        itemDto.setAvailable(true);
        itemDto.setRequestId(request.getId());

        ItemDto createdItem = itemService.create(
                owner.getId(), itemDto);

        flushAndClear();

        ItemRequestDto result = itemRequestService.findById(
                requestor.getId(), request.getId());

        assertEquals(1, result.getItems().size());

        ItemRequestResponseDto response =
                result.getItems().getFirst();

        assertEquals(createdItem.getId(), response.getId());
        assertEquals("Bosch Drill", response.getName());
        assertEquals(owner.getId(), response.getOwnerId());
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private ItemRequestCreateDto createRequestDto(
            String description) {

        ItemRequestCreateDto dto = new ItemRequestCreateDto();
        dto.setDescription(description);
        return dto;
    }

    private ItemRequest createRequest(
            User requestor, String description,
            LocalDateTime created) {

        ItemRequest request = new ItemRequest();
        request.setRequestor(requestor);
        request.setDescription(description);
        request.setCreated(created);
        return itemRequestRepository.save(request);
    }

    private Item createItem(
            User owner, ItemRequest request, String name) {

        Item item = new Item();
        item.setName(name);
        item.setDescription("Description of " + name);
        item.setAvailable(true);
        item.setOwner(owner);
        item.setRequest(request);
        return itemRepository.save(item);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}