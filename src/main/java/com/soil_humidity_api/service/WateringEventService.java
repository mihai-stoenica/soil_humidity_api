package com.soil_humidity_api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soil_humidity_api.dto.ws.WateringAckDto;
import com.soil_humidity_api.dto.ws.WateringCompletedDto;
import com.soil_humidity_api.entity.Device;
import com.soil_humidity_api.entity.Preset;
import com.soil_humidity_api.entity.WateringEvent;
import com.soil_humidity_api.repository.DeviceRepository;
import com.soil_humidity_api.repository.PresetRepository;
import com.soil_humidity_api.repository.WateringEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WateringEventService {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DeviceRepository deviceRepository;
    private final PresetRepository presetRepository;
    private final WateringEventRepository wateringEventRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public void handleWateringCompletion(String topic, String payload) {
        try {
            String[] parts = topic.split("/");
            if (parts.length < 3) {
                log.warn("Ignoring watering message with unexpected topic format: {}", topic);
                return;
            }

            String deviceKey = parts[2];
            WateringAckDto ack = objectMapper.readValue(payload, WateringAckDto.class);

            if (ack.presetId() == null || ack.triggerType() == null) {
                log.warn("Invalid watering completion payload from device {}: {}", deviceKey, payload);
                return;
            }

            Optional<Device> optionalDevice = deviceRepository.findByApiKey(deviceKey);
            if (optionalDevice.isEmpty()) {
                log.warn("Watering completion received for unknown device apiKey: {}", deviceKey);
                return;
            }
            Device device = optionalDevice.get();

            Optional<Preset> optionalPreset = presetRepository.findById(ack.presetId());
            if (optionalPreset.isEmpty()) {
                log.warn("Watering completion references unknown presetId {} for device {}", ack.presetId(), device.getId());
                return;
            }
            Preset preset = optionalPreset.get();

            if (!preset.getDevice().getId().equals(device.getId())) {
                log.warn("Preset {} does not belong to device {}", preset.getId(), device.getId());
                return;
            }

            WateringEvent event = new WateringEvent();
            event.setDevice(device);
            event.setPreset(preset);
            event.setTriggerType(ack.triggerType());

            WateringEvent saved = wateringEventRepository.save(event);

            device.setConnected(true);
            device.setLastSeen(Instant.now());
            device.setPendingCommandAt(null);
            deviceRepository.save(device);

            log.info(
                    "Recorded watering event {} for device {} (preset {}, trigger {})",
                    saved.getId(), device.getId(), preset.getId(), saved.getTriggerType()
            );

            WateringCompletedDto notification = new WateringCompletedDto(
                    saved.getId(),
                    device.getId(),
                    preset.getId(),
                    saved.getTriggerType(),
                    saved.getTimestamp()
            );
            messagingTemplate.convertAndSend("/topic/device/" + device.getId() + "/watering", notification);
        } catch (Exception e) {
            log.error("Failed to process watering completion from topic {}: {}", topic, e.getMessage());
        }
    }
}
