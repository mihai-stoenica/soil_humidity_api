package com.soil_humidity_api.repository;

import com.soil_humidity_api.entity.WateringEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WateringEventRepository extends JpaRepository<WateringEvent, Long> {
}
