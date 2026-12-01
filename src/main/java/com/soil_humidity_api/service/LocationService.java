package com.soil_humidity_api.service;

import com.soil_humidity_api.dto.GeocodingLocationResponseDto;
import com.soil_humidity_api.entity.Location;
import com.soil_humidity_api.repository.LocationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
public class LocationService {

    private static final Duration GEOCODING_TIMEOUT = Duration.ofSeconds(10);

    private final WebClient geocodingWebClient;
    private final LocationRepository locationRepository;

    public LocationService(
            @Qualifier("geocodingWebClient") WebClient geocodingWebClient,
            LocationRepository locationRepository
    ) {
        this.geocodingWebClient = geocodingWebClient;
        this.locationRepository = locationRepository;
    }

    public Location getOrFetchLocation(Long apiId) {
        return locationRepository.findByApiId(apiId)
                .orElseGet(() -> fetchAndSaveLocation(apiId));
    }

    private Location fetchAndSaveLocation(Long apiId) {
        GeocodingLocationResponseDto dto = fetchFromGeocodingApi(apiId);
        validateLocationData(apiId, dto);

        Location location = new Location();
        location.setApiId(dto.id());
        location.setName(dto.name());
        location.setLatitude(dto.latitude());
        location.setLongitude(dto.longitude());
        location.setElevation(dto.elevation());
        location.setCountry(dto.country());

        try {
            return locationRepository.save(location);
        } catch (DataIntegrityViolationException ex) {
            return locationRepository.findByApiId(apiId)
                    .orElseThrow(() -> ex);
        }
    }

    private GeocodingLocationResponseDto fetchFromGeocodingApi(Long apiId) {
        try {
            return geocodingWebClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .queryParam("id", apiId)
                            .build())
                    .retrieve()
                    .bodyToMono(GeocodingLocationResponseDto.class)
                    .timeout(GEOCODING_TIMEOUT)
                    .onErrorMap(
                            TimeoutException.class,
                            ex -> new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Geocoding service timed out")
                    )
                    .block();
        } catch (WebClientResponseException.BadRequest | WebClientResponseException.NotFound ex) {
            log.warn("Geocoding location not found for apiId {}: {}", apiId, ex.getResponseBodyAsString());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Location not found for ID: " + apiId);
        } catch (WebClientResponseException | WebClientRequestException ex) {
            log.error("Failed to fetch location {} from geocoding API: {}", apiId, ex.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to fetch location from geocoding service");
        }
    }

    private void validateLocationData(Long apiId, GeocodingLocationResponseDto dto) {
        if (dto == null
                || dto.id() == null
                || dto.name() == null
                || dto.latitude() == null
                || dto.longitude() == null
                || dto.elevation() == null
                || dto.country() == null) {
            log.warn("Incomplete location data returned by geocoding API for apiId {}: {}", apiId, dto);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Incomplete location data for ID: " + apiId);
        }
    }
}
