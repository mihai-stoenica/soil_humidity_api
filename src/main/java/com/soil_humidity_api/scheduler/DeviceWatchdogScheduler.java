package com.soil_humidity_api.scheduler;

import com.soil_humidity_api.entity.Device;
import com.soil_humidity_api.repository.DeviceRepository;
import com.soil_humidity_api.service.DeviceStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceWatchdogScheduler {

    private final DeviceRepository deviceRepository;
    private final IMqttClient mqttClient;

    @Scheduled(fixedRateString = "PT15M")
    public void markStaleDevicesOffline() {
        Instant cutoff = Instant.now().minus(DeviceStatusService.STALENESS_THRESHOLD);
        List<Device> staleDevices = deviceRepository.findStaleConnectedDevices(cutoff);

        if (staleDevices.isEmpty()) {
            return;
        }

        for (Device device : staleDevices) {
            device.setConnected(false);
            device.setPendingCommandAt(null);
            deviceRepository.save(device);

            log.warn("Device {} (apiKey={}) marked offline by watchdog (lastSeen={})",
                    device.getId(), device.getApiKey(), device.getLastSeen());

            publishOfflineStatus(device);
        }
    }

    private void publishOfflineStatus(Device device) {
        if (!mqttClient.isConnected()) {
            return;
        }

        try {
            MqttMessage offlineMessage = new MqttMessage("offline".getBytes(StandardCharsets.UTF_8));
            offlineMessage.setQos(1);
            offlineMessage.setRetained(true);
            mqttClient.publish("soil/device/" + device.getApiKey() + "/status", offlineMessage);
        } catch (Exception e) {
            log.error("Failed to publish retained offline status for device {}: {}", device.getId(), e.getMessage());
        }
    }
}
