
package com.medichannel.room.repository;

import com.medichannel.room.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RoomRepository extends JpaRepository<Room, UUID> {

    Optional<Room> findByIdAndActiveTrue(UUID id);

    List<Room> findByActiveTrue();

    boolean existsByRoomNameIgnoreCase(String roomName);

}
