package com.crypto.pqc.state;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Persisted device firmware state (version + SHA3 hash of installed firmware).
 * Written by {@link DeviceStateManager} to {@code device_state.json} and {@code iot_database.db}.
 */
public class DeviceState {

    public String currentVersion;
    public byte[] storedHash;

    public DeviceState() {}

    @JsonCreator
    public DeviceState(
            @JsonProperty("currentVersion") String currentVersion,
            @JsonProperty("storedHash") byte[] storedHash) {
        this.currentVersion = currentVersion;
        this.storedHash = storedHash;
    }
}
