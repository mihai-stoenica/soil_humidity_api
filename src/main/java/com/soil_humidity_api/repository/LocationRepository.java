package com.soil_humidity_api.repository;

import com.soil_humidity_api.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LocationRepository extends JpaRepository<Location, Long> {
    Optional<Location> findByApiId(Long apiId);
}
