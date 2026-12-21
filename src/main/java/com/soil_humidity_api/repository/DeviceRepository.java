package com.soil_humidity_api.repository;

import com.soil_humidity_api.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    Optional<Device> findByApiKey(String apiKey);
    boolean existsByApiKey(String apiKey);
    boolean existsByIdAndUserEmail(Long id, String email);
    Optional<Device> findById(Long id);

    @Query("SELECT d FROM Device d WHERE d.connected = true AND (d.lastSeen IS NULL OR d.lastSeen < :cutoff)")
    List<Device> findStaleConnectedDevices(@Param("cutoff") Instant cutoff);
}
