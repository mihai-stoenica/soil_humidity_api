CREATE TABLE `user` (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE location (
    id BIGINT NOT NULL AUTO_INCREMENT,
    api_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    elevation DOUBLE NOT NULL,
    country VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_location_api_id UNIQUE (api_id)
);

CREATE TABLE device (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255),
    api_key VARCHAR(255),
    secret VARCHAR(255),
    connected BIT(1) NOT NULL DEFAULT b'0',
    user_id BIGINT,
    active_preset_id BIGINT,
    last_humidity INT,
    last_temperature FLOAT,
    last_seen DATETIME(6),
    pending_command_at DATETIME(6),
    location_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_device_api_key UNIQUE (api_key),
    CONSTRAINT uk_device_active_preset_id UNIQUE (active_preset_id),
    CONSTRAINT fk_device_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_device_location FOREIGN KEY (location_id) REFERENCES location (id)
);

CREATE TABLE preset (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL DEFAULT 'Default',
    watering_time INT,
    device_id BIGINT NOT NULL,
    pattern ENUM('CONTINUOUS', 'STEP') NOT NULL,
    steps INT,
    delay INT,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id),
    CONSTRAINT fk_preset_device FOREIGN KEY (device_id) REFERENCES device (id)
);

ALTER TABLE device
    ADD CONSTRAINT fk_device_active_preset FOREIGN KEY (active_preset_id) REFERENCES preset (id);

CREATE TABLE record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    humidity INT NOT NULL,
    temperature FLOAT NOT NULL,
    light_level FLOAT NOT NULL,
    timestamp DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_record_device FOREIGN KEY (device_id) REFERENCES device (id),
    INDEX idx_record_device_timestamp (device_id, timestamp)
);

CREATE TABLE weather (
    id BIGINT NOT NULL AUTO_INCREMENT,
    timestamp DATETIME(6) NOT NULL,
    temperature FLOAT NOT NULL,
    wind_speed FLOAT NOT NULL,
    cloud_cover INT NOT NULL,
    relative_humidity INT NOT NULL,
    location_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_weather_location FOREIGN KEY (location_id) REFERENCES location (id),
    INDEX idx_weather_location_timestamp (location_id, timestamp)
);

CREATE TABLE watering_event (
    id BIGINT NOT NULL AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    preset_id BIGINT NOT NULL,
    timestamp DATETIME(6) NOT NULL,
    trigger_type ENUM('MANUAL', 'SCHEDULED') NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_watering_event_device FOREIGN KEY (device_id) REFERENCES device (id),
    CONSTRAINT fk_watering_event_preset FOREIGN KEY (preset_id) REFERENCES preset (id),
    INDEX idx_watering_event_device_timestamp (device_id, timestamp)
);
