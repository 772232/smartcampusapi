package com.smartcampus.api.service;
 
import com.smartcampus.api.model.Room;
 
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
 
public class RoomService {
 
    private static final RoomService INSTANCE = new RoomService();
 
    public static RoomService getInstance() {
        return INSTANCE;
    }
 
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
 
    private RoomService() {}
 
    public Collection<Room> getAllRooms() {
        return rooms.values();
    }
 
    public Room getRoom(String id) {
        return rooms.get(id);
    }
 
    public Room addRoom(Room room) {
        rooms.put(room.getId(), room);
        return room;
    }
 
    public boolean deleteRoom(String id) {
        return rooms.remove(id) != null;
    }
}
 