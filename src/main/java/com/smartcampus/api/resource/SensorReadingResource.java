package com.smartcampus.api.resource;
 
import com.smartcampus.api.dto.ErrorResponse;
import com.smartcampus.api.exception.SensorUnavailableException;
import com.smartcampus.api.model.Sensor;
import com.smartcampus.api.model.SensorReading;
import com.smartcampus.api.service.SensorReadingService;
import com.smartcampus.api.service.SensorService;
 
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriBuilder;
import java.net.URI;
import java.util.List;
import java.util.UUID;
 
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorReadingResource {
 
    private final String sensorId;
 
    private static final SensorReadingService sensorReadingService = SensorReadingService.getInstance();
    private static final SensorService sensorService = SensorService.getInstance();
 
    public SensorReadingResource(String sensorId) {
        this.sensorId = sensorId;
    }
 
    @GET
    public Response getReadings() {
        Sensor sensor = sensorService.getSensor(sensorId);
        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse(404, "Not Found", "Sensor '" + sensorId + "' not found"))
                    .build();
        }
        List<SensorReading> readings = sensorReadingService.getReadingsForSensor(sensorId);
        return Response.ok(readings).build();
    }
 
    @POST
    public Response addReading(SensorReading reading) {
        Sensor sensor = sensorService.getSensor(sensorId);
        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(new ErrorResponse(404, "Not Found", "Sensor '" + sensorId + "' not found"))
                    .build();
        }
 
        if ("MAINTENANCE".equalsIgnoreCase(sensor.getStatus())
                || "OFFLINE".equalsIgnoreCase(sensor.getStatus())) {
            throw new SensorUnavailableException(
                    "Sensor '" + sensorId + "' is currently " + sensor.getStatus().toUpperCase()
                    + " and cannot accept new readings."
            );
        }
 
        if (reading.getId() == null || reading.getId().trim().isEmpty()) {
            reading.setId(UUID.randomUUID().toString());
        }
 
        // FIXED: Auto-populate timestamp if not provided by client.
        if (reading.getTimestamp() == 0) {
            reading.setTimestamp(System.currentTimeMillis());
        }
 
        sensorReadingService.addReading(sensorId, reading);
 
        sensor.setCurrentValue(reading.getValue());
 
        URI location = UriBuilder.fromPath("/api/v1/sensors/{sensorId}/readings/{readingId}")
                .build(sensorId, reading.getId());
        return Response.created(location).entity(reading).build();
    }
}