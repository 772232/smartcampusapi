package com.smartcampus.api.service;
 
import com.smartcampus.api.model.SensorReading;
 
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
 
public class SensorReadingService {
 
    private static final SensorReadingService INSTANCE = new SensorReadingService();
 
    public static SensorReadingService getInstance() {
        return INSTANCE;
    }
 
    private final Map<String, List<SensorReading>> readingsBySensor = new ConcurrentHashMap<>();
 
    private SensorReadingService() {}
 
    public List<SensorReading> getReadingsForSensor(String sensorId) {
        return Collections.unmodifiableList(
                readingsBySensor.getOrDefault(sensorId, new ArrayList<>())
        );
    }
 
    public SensorReading addReading(String sensorId, SensorReading reading) {
        readingsBySensor
                .computeIfAbsent(sensorId, k -> new CopyOnWriteArrayList<>())
                .add(reading);
        return reading;
    }
}