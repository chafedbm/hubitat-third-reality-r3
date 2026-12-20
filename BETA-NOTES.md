# Beta 3.13.37

## Validation

Hubitat compiled this standalone driver. Hardware testing remains pending.

The prior driver read the four presence settings and TVOC alert settings on a sensor running **v1.00.40**. This does not establish that the standalone driver works on hardware. Firmware v1.00.40 was the latest listed by Third Reality when checked.

## Switching drivers

### 1337 to built-in

1. Run clearHubitatStates on the Commands page.
2. Change Type to Third Reality Multi-Function Night Light R3 and save.
3. Run Configure, then Refresh if available.

### Built-in to 1337

1. Change Type to 1337 Third Reality R3 and save.
2. Run clearHubitatStates.
3. Run Configure and Refresh.

The cleanup removes current Hubitat attribute values and this driver's internal state. Incoming Zigbee reports may repopulate values. Sensor settings remain intact.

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
