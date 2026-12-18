package ru.practicum.shareit.booking.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingStatus;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByBooker_Id(Long bookerId, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByBooker_IdAndStartLessThanEqualAndEndGreaterThan(
            Long bookerId, LocalDateTime start, LocalDateTime end, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByBooker_IdAndEndLessThanEqual(
            Long bookerId, LocalDateTime end, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByBooker_IdAndStartGreaterThan(
            Long bookerId, LocalDateTime start, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByBooker_IdAndStatus(
            Long bookerId, BookingStatus status, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByItem_Owner_Id(Long ownerId, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByItem_Owner_IdAndStartLessThanEqualAndEndGreaterThan(
            Long ownerId, LocalDateTime start, LocalDateTime end, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByItem_Owner_IdAndEndLessThanEqual(
            Long ownerId, LocalDateTime end, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByItem_Owner_IdAndStartGreaterThan(
            Long ownerId, LocalDateTime start, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByItem_Owner_IdAndStatus(
            Long ownerId, BookingStatus status, Sort sort);

    @EntityGraph(attributePaths = {"item", "booker"})
    List<Booking> findAllByItem_IdInAndStatusOrderByStartAsc(
            List<Long> itemIds, BookingStatus status);

    boolean existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
            Long bookerId,
            Long itemId,
            BookingStatus status,
            LocalDateTime end);
}