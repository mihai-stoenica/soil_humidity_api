package com.soil_humidity_api.dto.ws;

import com.soil_humidity_api.enums.Pattern;
import com.soil_humidity_api.enums.TriggerType;
import jakarta.validation.constraints.NotNull;

public record ContinuousSensorCommandDto(
        @NotNull
        Integer command,
        @NotNull
        Integer duration,
        @NotNull
        Pattern pattern,
        @NotNull
        Long presetId,
        @NotNull
        TriggerType triggerType
) {
}
