# 1337 Third Reality R3

Standalone Hubitat driver, version **3.13.37_03**, for Third Reality model 3RPL01084Z. Developed with OpenAI Codex.

## Install

1. In Hubitat open **Drivers Code** and select **New Driver**.
2. Paste the contents of [31337-Third-Reality-R3.groovy](31337-Third-Reality-R3.groovy) and save.
3. Select **ThirdReality Smart Presence Sensor R3 Codex** as the device Type and save.
4. Follow the [beta notes](BETA-NOTES.md) to configure the device.

## Features

- Read and write detection distance, motion sensitivity, presence sensitivity and hold time.
- Read TVOC, control the alert threshold and enablement, and request calibration reset.
- Control light power, level, color, XY coordinates, color temperature, startup behavior and effects.
- Configure RGB transition duration in Preferences for color and XY commands.
- Read startup color temperature and light power-on behavior.
- Clear stored driver states and current attribute values with clearHubitatStates.
- Debug logging defaults off and automatically turns off after 30 minutes when enabled.

## Validation

Hubitat compiled the driver. Hardware validation of this standalone implementation is pending. The earlier driver successfully read presence and TVOC settings on an R3 running firmware v1.00.40. See the beta notes for the test checklist.

## References

Protocol identifiers and ranges were obtained from the [R3 Zigbee device definition](https://github.com/Koenkk/zigbee-herdsman-converters/blob/master/src/devices/third_reality.ts) and [Hubitat driver documentation](https://docs2.hubitat.com/en/developer/driver/overview). The implementation was written separately for this project. The earlier [community discussion](https://community.hubitat.com/t/new-thirdreality-zigbee-smart-presence-sensor-r3/162206) helped identify the desired features.
