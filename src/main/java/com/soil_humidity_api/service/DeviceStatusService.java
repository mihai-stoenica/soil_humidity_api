package com.soil_humidity_api.service;

import com.soil_humidity_api.repository.DeviceRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@AllArgsConstructor
public class DeviceStatusService {
    public static final Duration STALENESS_THRESHOLD = Duration.ofMinutes(150);

    private final DeviceRepository deviceRepository;

    public void handleStatusUpdate(String topic, String status, boolean retained) {
        try {
            String[] parts = topic.split("/");
            if (parts.length < 3) {
                return;
            }
            String deviceKey = parts[2];

            deviceRepository.findByApiKey(deviceKey).ifPresent(device -> {
                boolean isOnline = "online".equalsIgnoreCase(status.trim());
                Instant now = Instant.now();

                if (isOnline) {
                    if (retained) {
                        if (device.getLastSeen() == null) {
                            device.setLastSeen(now);
                            device.setConnected(true);
                        } else if (!device.getLastSeen().isBefore(now.minus(STALENESS_THRESHOLD))) {
                            device.setConnected(true);
                        }
                    } else {
                        device.setConnected(true);
                        device.setLastSeen(now);
                    }
                } else {
                    device.setConnected(false);
                    device.setPendingCommandAt(null);
                }

                deviceRepository.save(device);
            });
        } catch (Exception e) {
            log.error("Error processing status on topic {}: {}", topic, e.getMessage());
        }
    }

}
