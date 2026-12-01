package com.soil_humidity_api.dto.ws;

import com.soil_humidity_api.enums.TriggerType;

import java.time.LocalDateTime;

public record WateringCompletedDto(
        Long eventId,
        Long deviceId,
        Long presetId,
        TriggerType triggerType,
        LocalDateTime timestamp
) {
}
