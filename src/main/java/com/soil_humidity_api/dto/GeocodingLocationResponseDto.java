package com.soil_humidity_api.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeocodingLocationResponseDto(
        Long id,
        String name,
        Double latitude,
        Double longitude,
        Double elevation,
        String country
) { }
