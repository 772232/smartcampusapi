package com.smartcampus.api.resource;
 
import com.smartcampus.api.dto.ErrorResponse;
import com.smartcampus.api.exception.RoomNotEmptyException;
import com.smartcampus.api.model.Room;
import com.smartcampus.api.service.RoomService;
 
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriBuilder;
import java.net.URI;
import java.util.Collection;
 
@Path("/api/v1/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RoomResource {
 

    private static final RoomService roomService = RoomService.getInstance();
 
    @GET
    public Response getRooms() {
        Collection<Room> rooms = roomService.getAllRooms();
        return Response.ok(rooms).build();
    }
 
    @POST
    public Response createRoom(Room room) {
        if (room == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(400, "Bad Request", "Request body is required"))
                    .build();
        }
        if (room.getId() == null || room.getId().trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(400, "Bad Request", "Room ID is required"))
                    .build();
        }
        if (roomService.getRoom(room.getId()) != null) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(new ErrorResponse(409, "Conflict", "Room with ID '" + room.getId() + "' already exists"))
                    .build();
        }
        roomService.addRoom(room);
 

        URI location = UriBuilder.fromPath("/api/v1/rooms/{id}").build(room.getId());
        return Response.created(location).entity(room).build();
    }
 
    @GET
    @Path("/{id}")
    public Response getRoom(@PathParam("id") String id) {
        Room room = roomService.getRoom(id);
        if (room == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse(404, "Not Found", "Room with ID '" + id + "' not found"))
                    .build();
        }
        return Response.ok(room).build();
    }
 
    @DELETE
    @Path("/{id}")
    public Response deleteRoom(@PathParam("id") String id) {
        Room room = roomService.getRoom(id);
        if (room == null) {

            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse(404, "Not Found", "Room with ID '" + id + "' not found"))
                    .build();
        }

        if (room.getSensorIds() != null && !room.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException(
                    "Room '" + id + "' cannot be deleted: it still has "
                    + room.getSensorIds().size() + " active sensor(s) assigned. "
                    + "Please remove all sensors before decommissioning this room."
            );
        }
        roomService.deleteRoom(id);
        return Response.noContent().build();
    }
}
 