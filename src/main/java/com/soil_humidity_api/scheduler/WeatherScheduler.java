package com.soil_humidity_api.scheduler;

import com.soil_humidity_api.dto.WeatherResponseDto;
import com.soil_humidity_api.entity.Location;
import com.soil_humidity_api.entity.Weather;
import com.soil_humidity_api.repository.LocationRepository;
import com.soil_humidity_api.repository.WeatherRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;

@Slf4j
@Component
public class WeatherScheduler {

    private static final Duration WEATHER_TIMEOUT = Duration.ofSeconds(10);
    private static final int MAX_CONCURRENCY = 5;

    private final WebClient weatherWebClient;
    private final WeatherRepository weatherRepository;
    private final LocationRepository locationRepository;

    public WeatherScheduler(
            @Qualifier("weatherWebClient") WebClient weatherWebClient,
            WeatherRepository weatherRepository,
            LocationRepository locationRepository
    ) {
        this.weatherWebClient = weatherWebClient;
        this.weatherRepository = weatherRepository;
        this.locationRepository = locationRepository;
    }

    @Scheduled(cron = "@hourly")
    public void fetchHourlyWeather() {
        log.info("Starting hourly weather fetch...");

        List<Location> locations = locationRepository.findAll();

        Flux.fromIterable(locations)
                .flatMap(this::fetchAndSaveWeatherForLocation, MAX_CONCURRENCY)
                .subscribe(
                        weather -> log.info("Saved weather for location {}", weather.getLocation().getId()),
                        error -> log.error("Weather fetch batch failed: {}", error.getMessage()),
                        () -> log.info("Hourly weather fetch completed for {} locations", locations.size())
                );
    }

    private Mono<Weather> fetchAndSaveWeatherForLocation(Location location) {
        return weatherWebClient.get()
                .uri(uriBuilder -> uriBuilder
                        .queryParam("latitude", location.getLatitude())
                        .queryParam("longitude", location.getLongitude())
                        .queryParam("current", "temperature_2m,relative_humidity_2m,cloud_cover,wind_speed_10m")
                        .build())
                .retrieve()
                .bodyToMono(WeatherResponseDto.class)
                .timeout(WEATHER_TIMEOUT)
                .map(response -> toWeatherEntity(response, location))
                .publishOn(Schedulers.boundedElastic())
                .map(weatherRepository::save)
                .doOnError(error -> log.error(
                        "Failed to fetch weather for location {}: {}",
                        location.getId(), error.getMessage()
                ))
                .onErrorResume(error -> Mono.empty());
    }

    private Weather toWeatherEntity(WeatherResponseDto response, Location location) {
        if (response == null || response.current() == null) {
            throw new IllegalStateException("Missing current weather data for location " + location.getId());
        }

        WeatherResponseDto.Current currentData = response.current();
        if (currentData.temperature() == null
                || currentData.windSpeed() == null
                || currentData.cloudCover() == null
                || currentData.relativeHumidity() == null) {
            throw new IllegalStateException("Incomplete weather data for location " + location.getId() + ": " + currentData);
        }

        Weather weatherEntity = new Weather();
        weatherEntity.setLocation(location);
        weatherEntity.setTemperature(currentData.temperature());
        weatherEntity.setWindSpeed(currentData.windSpeed());
        weatherEntity.setCloudCover(currentData.cloudCover());
        weatherEntity.setRelativeHumidity(currentData.relativeHumidity());

        return weatherEntity;
    }
}