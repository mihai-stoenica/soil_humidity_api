package com.soil_humidity_api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.soil_humidity_api.dto.ws.UserDataDto;
import com.soil_humidity_api.entity.Preset;
import com.soil_humidity_api.enums.Pattern;
import com.soil_humidity_api.enums.TriggerType;
import com.soil_humidity_api.mapper.ContinuousCommandMapper;
import com.soil_humidity_api.mapper.StepCommandMapper;
import com.soil_humidity_api.repository.DeviceRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@RestController
@AllArgsConstructor
public class SoilStompController {
    private static final Duration PENDING_COMMAND_TTL = Duration.ofMinutes(90);

    private final DeviceRepository deviceRepository;
    private final ContinuousCommandMapper continuousCommandMapper;
    private final StepCommandMapper stepCommandMapper;
    private final IMqttClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @MessageMapping("/user")
    @SendTo("/topic/user")
    public void handleUserMessage(@Valid @Payload UserDataDto payload, Principal principal) {

        String email = principal.getName();
        Long deviceId = payload.deviceId();

        if (deviceId == null) {
            return;
        }

        deviceRepository.findById(deviceId).ifPresent(device -> {

            if (!device.getUser().getEmail().equals(email)) {
                return;
            }

            if (!device.isConnected()) {
                log.warn("Ignoring watering command for offline device {}", device.getId());
                return;
            }

            Instant now = Instant.now();
            if (device.getPendingCommandAt() != null
                    && device.getPendingCommandAt().isAfter(now.minus(PENDING_COMMAND_TTL))) {
                log.warn("Ignoring duplicate watering command for device {} (previous command pending since {})",
                        device.getId(), device.getPendingCommandAt());
                return;
            }

            Preset preset = device.getActivePreset();
            if (preset == null) {
                log.warn("Device {} has no active preset", device.getId());
                return;
            }

            Object commandPayload = null;
            if (preset.getPattern() == Pattern.CONTINUOUS) {
                commandPayload = continuousCommandMapper.toDto(preset, payload, TriggerType.MANUAL);
            } else if (preset.getPattern() == Pattern.STEP) {
                commandPayload = stepCommandMapper.toDto(preset, payload, TriggerType.MANUAL);
            }

            if (commandPayload == null) {
                return;
            }

            try {
                String json = objectMapper.writeValueAsString(commandPayload);
                MqttMessage mqttMessage = new MqttMessage(json.getBytes());
                mqttMessage.setQos(1);
                mqttMessage.setRetained(false);

                client.publish(
                        "soil/device/" + device.getApiKey() + "/command",
                        mqttMessage
                );

                device.setPendingCommandAt(now);
                deviceRepository.save(device);
            } catch (Exception e) {
                log.error("Error while sending command to device {}: {}", device.getId(), e.getMessage());
            }
        });

    }
}

