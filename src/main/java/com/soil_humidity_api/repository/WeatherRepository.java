package com.soil_humidity_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.soil_humidity_api.entity.Weather;

public interface WeatherRepository extends JpaRepository<Weather, Long> {

}
