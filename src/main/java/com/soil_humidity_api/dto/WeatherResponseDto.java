package com.soil_humidity_api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherResponseDto(
        @JsonProperty("current") Current current
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Current(
            @JsonProperty("temperature_2m") Float temperature,
            @JsonProperty("wind_speed_10m") Float windSpeed,
            @JsonProperty("cloud_cover") Integer cloudCover,
            @JsonProperty("relative_humidity_2m") Integer relativeHumidity
    ) {}
}