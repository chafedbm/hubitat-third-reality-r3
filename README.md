# 1337 Third Reality R3

Standalone Hubitat driver, version **3.13.37_05**, for Third Reality model 3RPL01084Z. Developed with OpenAI Codex.

## Update an existing installation

Open **Drivers Code** and select the existing **ThirdReality Smart Presence Sensor R3 Codex** entry. Use **Import** with the [raw driver URL](https://raw.githubusercontent.com/chafedbm/hubitat-third-reality-r3/main/31337-Third-Reality-R3.groovy), then **Save**. Reopen the device and run **Read Light State** to refresh the displayed version. Keep the existing Type, states and rules.

## First installation

1. In Hubitat open **Drivers Code** and select **New Driver**.
2. Paste the contents of [31337-Third-Reality-R3.groovy](31337-Third-Reality-R3.groovy) and save.
3. Select **ThirdReality Smart Presence Sensor R3 Codex** as the device Type and save.
4. Follow the [beta notes](BETA-NOTES.md) to configure the device.

## Features

- Read and write detection distance, motion sensitivity, presence sensitivity and hold time.
- Read TVOC, control the alert threshold and enablement, and request calibration reset.
- Control light power, level, color, XY coordinates, color temperature, startup behavior and effects.
- Use Hubitat Set Color (HSB), direct RGB channels, XY or tunable white. Read the reported mode, color name, RGB hex at full brightness and level separately.
- Set transitions for RGB, color temperature, brightness, On and Off. Choose minimum brightness, dimming rate and the minimum lux change published to Hubitat.
- Run **Read Light State** to query the light without reading or changing the radar or air settings.
- Read startup color temperature and light power-on behavior.
- Clear stored driver states and current attribute values with clearHubitatStates.
- Debug logging defaults off and automatically turns off after 30 minutes when enabled.

For flash commands, numbered effects, optional hue in degrees and inferred network status, see the [test checklist](BETA-NOTES.md).

## Rule Machine

Use **Set Color** with hue, saturation and level from 0 to 100. To override the RGB transition for one action, run the custom command `setColorWithTransition(hue, saturation, level, seconds)`. For cyan at half brightness, use `setColorWithTransition(50, 100, 50, 2)` or `setRGB(0, 128, 128)`. The largest RGB channel sets brightness. Three zeros request Off.

Use `setColorTemperature(4000, 35, 1)` for 4000 K at 35% with a one-second fade. The device uses reciprocal megakelvin (mired) units, so reported Kelvin values can differ slightly. Check `colorMode` to tell which color settings are active. RGB and CT attributes retain their last reported values.

**Set White Preset** offers labeled Kelvin choices with optional level and transition seconds. Bright White is a driver shortcut for 4000 K. Hubitat assigns its own reported color name, which may differ from the preset.

| Requested | R3 readback | Hubitat color name during testing |
| --- | --- | --- |
| 2700 K | 2703 K | Incandescent |
| 3000 K | 3003 K | Soft White |
| 3500 K | 3497 K | Warm White |
| 4000 K | 4000 K | Moonlight |
| 4500 K | 4505 K | Horizon |
| 5000 K | 5000 K | Horizon |
| 5500 K | 5495 K | Daylight |
| 6000 K | 5988 K | Electronic |
| 6500 K | 6494 K | Skylight |

Use standalone **Delay** actions to space colors. Starting another copy of a delayed rule can interleave both sequences. See the [beta notes](BETA-NOTES.md) for tests and limits.

## References

Protocol identifiers and ranges were obtained from the [R3 Zigbee device definition](https://github.com/Koenkk/zigbee-herdsman-converters/blob/master/src/devices/third_reality.ts) and [Hubitat driver documentation](https://docs2.hubitat.com/en/developer/driver/overview). The implementation was written separately for this project. The earlier [community discussion](https://community.hubitat.com/t/new-thirdreality-zigbee-smart-presence-sensor-r3/162206) helped identify the desired features.
