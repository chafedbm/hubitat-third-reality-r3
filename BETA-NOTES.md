# Beta 3.13.37_02

## Validation

Hubitat compiled this standalone driver. Hardware testing remains pending.

The prior driver read the four presence settings and TVOC alert settings on a sensor running **v1.00.40**. This does not establish that the standalone driver works on hardware. Firmware v1.00.40 was the latest listed by Third Reality when checked.

## Switching drivers

### Custom to built-in

1. Run clearHubitatStates on the Commands page.
2. Change Type to Third Reality Multi-Function Night Light R3 and save.
3. Run Configure, then Refresh if available.

### Built-in to custom

1. Change Type to ThirdReality Smart Presence Sensor R3 Codex and save.
2. Run clearHubitatStates.
3. Run Configure and Refresh.

The cleanup calls deleteAllStates() for stored state and atomic state, followed by deleteAllCurrentStates() for current attribute values. Incoming Zigbee reports may repopulate values. Sensor settings remain intact. This revised cleanup requires Hubitat testing; if it fails, use the built-in Device driver and its Delete All States and Delete All Current States commands.

## Testing checklist

- Verify motion and vacancy while seated.
- Read all hardware settings and compare against the built-in driver.
- Change one setting at a time and verify readback.
- Test light power, dimming, XY color, color temperature and startup behavior.
- Test TVOC alert settings. Calibration reset changes the sensor's calibration, so run it only intentionally.
- Test clearHubitatStates and both switching directions.
- Enable debug logging only while investigating issues. It turns off after 30 minutes.

Report firmware, Hubitat version and relevant logs with issues. Some Zigbee attributes may be unsupported on older firmware.

Description text logging defaults on for selected state changes. Debug logging defaults off and turns off after 30 minutes. TVOC and lux updates do not generate description info logs.
