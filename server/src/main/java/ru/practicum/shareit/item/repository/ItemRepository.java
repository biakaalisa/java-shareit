package ru.practicum.shareit.item.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.shareit.item.Item;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findAllByOwner_IdOrderByIdAsc(Long ownerId);

    @Query("""
            SELECT i
            FROM Item i
            WHERE i.available = true
            AND (
                LOWER(i.name) LIKE LOWER(CONCAT('%', :text, '%'))
                OR LOWER(i.description) LIKE LOWER(CONCAT('%', :text, '%'))
            )
            """)
    List<Item> search(@Param("text") String text);

    @EntityGraph(attributePaths = {"owner", "request"})
    List<Item> findAllByRequest_IdOrderByIdAsc(Long requestId);

    @EntityGraph(attributePaths = {"owner", "request"})
    List<Item> findAllByRequest_IdInOrderByIdAsc(List<Long> requestIds);
}