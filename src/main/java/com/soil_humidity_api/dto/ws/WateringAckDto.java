package com.soil_humidity_api.dto.ws;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.soil_humidity_api.enums.TriggerType;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WateringAckDto(
        Long presetId,
        TriggerType triggerType
) {
}
