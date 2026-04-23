package com.smartcampus.api.resource;
 
import com.smartcampus.api.dto.ErrorResponse;
import com.smartcampus.api.exception.LinkedResourceNotFoundException;
import com.smartcampus.api.model.Sensor;
import com.smartcampus.api.service.RoomService;
import com.smartcampus.api.service.SensorService;
 
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriBuilder;
import java.net.URI;
import java.util.Collection;
 
@Path("/api/v1/sensors")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorResource {
 
    private static final SensorService sensorService = SensorService.getInstance();
    private static final RoomService roomService = RoomService.getInstance();
 
    @GET
    public Response getSensors(@QueryParam("type") String type) {
        Collection<Sensor> result = (type != null && !type.trim().isEmpty())
                ? sensorService.getSensorsByType(type)
                : sensorService.getAllSensors();
        return Response.ok(result).build();
    }
 
    @POST
    public Response createSensor(Sensor sensor) {
        if (sensor == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(400, "Bad Request", "Request body is required"))
                    .build();
        }
        if (sensor.getRoomId() == null || sensor.getRoomId().trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(400, "Bad Request", "roomId is required"))
                    .build();
        }

        if (roomService.getRoom(sensor.getRoomId()) == null) {
            throw new LinkedResourceNotFoundException(
                    "The referenced roomId '" + sensor.getRoomId()
                    + "' does not exist. Ensure the room is created before registering a sensor."
            );
        }
        if (sensor.getId() == null || sensor.getId().trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(400, "Bad Request", "Sensor ID is required"))
                    .build();
        }
 
        sensorService.addSensor(sensor);
 
        roomService.getRoom(sensor.getRoomId()).getSensorIds().add(sensor.getId());
 
        URI location = UriBuilder.fromPath("/api/v1/sensors/{id}").build(sensor.getId());
        return Response.created(location).entity(sensor).build();
    }
 
    @GET
    @Path("/{sensorId}")
    public Response getSensor(@PathParam("sensorId") String sensorId) {
        Sensor sensor = sensorService.getSensor(sensorId);
        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse(404, "Not Found", "Sensor '" + sensorId + "' not found"))
                    .build();
        }
        return Response.ok(sensor).build();
    }
 

    @Path("/{sensorId}/readings")
    public SensorReadingResource getSensorReadingResource(@PathParam("sensorId") String sensorId) {
        return new SensorReadingResource(sensorId);
    }
}