package com.smartcampus.api.service;
 
import com.smartcampus.api.model.Sensor;
 
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
 
public class SensorService {
 
    private static final SensorService INSTANCE = new SensorService();
 
    public static SensorService getInstance() {
        return INSTANCE;
    }
 
    private final Map<String, Sensor> sensors = new ConcurrentHashMap<>();
 
    private SensorService() {}
 
    public Collection<Sensor> getAllSensors() {
        return sensors.values();
    }
 
    public Collection<Sensor> getSensorsByType(String type) {
        return sensors.values().stream()
                .filter(s -> s.getType() != null && s.getType().equalsIgnoreCase(type))
                .collect(Collectors.toList());
    }
 
    public Sensor addSensor(Sensor sensor) {
        sensors.put(sensor.getId(), sensor);
        return sensor;
    }
 
    public Sensor getSensor(String id) {
        return sensors.get(id);
    }
}
 