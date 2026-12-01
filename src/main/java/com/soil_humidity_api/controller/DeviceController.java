package com.soil_humidity_api.controller;

import com.soil_humidity_api.dto.request.DeviceClaimDto;
import com.soil_humidity_api.dto.response.DeviceDto;
import com.soil_humidity_api.entity.Device;
import com.soil_humidity_api.entity.Location;
import com.soil_humidity_api.entity.Preset;
import com.soil_humidity_api.entity.User;
import com.soil_humidity_api.mapper.DeviceMapper;
import com.soil_humidity_api.repository.DeviceRepository;
import com.soil_humidity_api.repository.UserRepository;
import com.soil_humidity_api.service.LocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceRepository deviceRepository;
    private final UserRepository userRepository;
    private final DeviceMapper deviceMapper;
    private final PasswordEncoder passwordEncoder;
    private final LocationService locationService;

    @PostMapping("/claim")
    public ResponseEntity<?> claimDevice(@Valid @RequestBody DeviceClaimDto request) {
        String email = Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getName();
        User user = userRepository.findByEmail(email).orElseThrow();

        if (deviceRepository.existsByApiKey(request.apiKey())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Device already claimed by someone!"));
        }

        Location location = locationService.getOrFetchLocation(request.locationId());

        Preset preset = new Preset(request.watering_time());

        String hashedSecret = passwordEncoder.encode(request.secret());
        assert hashedSecret != null;

        Device device = new Device(request.name(), request.apiKey(), hashedSecret);
        preset.setDevice(device);
        device.setUser(user);
        device.setLocation(location);
        device.addPreset(preset);
        deviceRepository.save(device);

        DeviceDto response = deviceMapper.toDto(device);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/")
    public ResponseEntity<?> getAll() {
        String email = Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getName();

        User user = userRepository.findByEmail(email).orElseThrow();

        List<DeviceDto> devices = user.getDevices()
                .stream()
                .map(deviceMapper::toDto)
                .toList();

        return ResponseEntity.ok(devices);
    }


    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(#device, 'READ')")
    public ResponseEntity<?> getOne(@PathVariable("id") Device device) {
        if(device == null) {
            return ResponseEntity.notFound().build();
        }

        String email = Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getName();
        Optional<User> optionalUser = userRepository.findByEmail(email);

        if(optionalUser.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        User currentUser = optionalUser.get();

        if (!device.getUser().getId().equals(currentUser.getId())) {
            return ResponseEntity.status(403).build();
        }
        DeviceDto response = deviceMapper.toDto(device);
        return ResponseEntity.ok(response);
    }

}
