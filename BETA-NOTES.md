# Beta 3.13.37_05

## Changes and test checklist for 3.13.37_05

- Added Hubitat Light and LightEffects. Run Read Light State or save preferences to populate the effect list. Effect 0 stops, 1 cycles colors, 2 blinks, 3 breathes, 4 requests Okay and 5 requests Channel Change. Next and Previous wrap. Effect names describe requests because the R3 does not report effect state.
- Try Flash Once, then Flash and Flash Off. Flash repeats the Zigbee blink request every two seconds until stopped. Off cancels scheduled repeats. Test Flash White and Flash Green from both RGB and CT. They temporarily change the light and attempt to restore the previously reported settings after one second. A new lighting command can interrupt restoration. Read Light State first if the prior color is unknown.
- Added 200 and 400 ms transitions. RGB and CT can follow the level transition time. Optional degree mode changes Set Color, Set Hue and hue reports to 0-360. Leave it disabled for existing percentage rules. Set Color With Transition always uses 0-100.
- Network status estimates activity from received Zigbee frames. After 90 minutes of silence it reports offline until another frame arrives. Unknown means no samples yet.
- New effects and timing controls need physical testing. No Hue bridge or group settings are required.

## Light control and reporting in 3.13.37_04

- The driver sends the power or brightness command first and the color command 100 ms later. Only reads follow the transition. Earlier versions could issue a delayed brightness command that switched the light back on after Off.
- A native Off during a level fade stops the ramp first. A fresh On report after the requested shutoff can trigger one additional Off. A newer On, color or brightness request cancels that check.
- Color temperature arguments now follow Hubitat's order of Kelvin, optional brightness and optional transition time. Review any custom calls that worked around the former order.
- Added `setWhitePreset`, `setRGB`, `setColorWithTransition`, `readLightState`, `startLevelChange` and `stopLevelChange`. See the [examples](README.md#rule-machine).
- Read both XY coordinates together, process additional attributes in a report, and derive hue and saturation from the pair. Use the reported RGB or CT mode to select the color name. The device controls the path between colors.
- The existing RGB preference is preserved. Default level and CT transitions are one second. On and Off use native commands by default. Other preferences control minimum nonzero level, continuous dimming rate and the lux change required to publish an event. The lux filter runs on the hub.
- Debug logging includes outgoing light frames. Debug stays off by default and automatically disables after 30 minutes when enabled.

## Validation of 3.13.37_04

Tested on one Third Reality **3RPL01084Z** with firmware **v1.00.40**. The checks compare commands with device-reported states. Visual color accuracy, flicker and perceived smoothness require observation.

- Two separate Rule Machine runs sent blue, cyan, green, Off, red, magenta and Off with four seconds between actions. The hub received the five target hues, 50% level and both Off reports with the two-second RGB transition.
- Three Off commands during separate RGB fades left the light off. Direct RGB magenta reached 50% and RGB zero switched off.
- Set White Preset returned 4000 K for Bright White and 5495 K for Daylight. Hubitat reported Moonlight and Daylight respectively.
- Nine white-light targets from 2700 K through 6500 K at 35% reported CT mode and the expected rounded values. See the [readback table](README.md#rule-machine).
- Checked the four detection settings and TVOC settings by reading them. No calibration, reset or sensitivity changes were required.
- Run `groovy tests/LightTest.groovy` from the repository root for offline command and parser tests with a simulated Zigbee interface.

## Limits

[Third Reality firmware notes](https://www.thirdreality.com/pages/firmware/smart-presence-sensor-r3) list exit levels 1-6. The [Zigbee2MQTT R3 definition](https://www.zigbee2mqtt.io/devices/3RPL01084Z.html) lists 1-4. This build accepts reports of 1-6 and retains the 1-4 write range until the extra levels are verified. The physical Level and Reset buttons have firmware-defined functions. No supported remapping interface was found.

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

## Changes in 3.13.37_03

Added the RGB transition time preference (default 1 second). Color and XY commands send the selected duration to the device. Smoothness and color path depend on the device.

## Further testing

- Verify motion and vacancy while seated.
- Read all hardware settings and compare against the built-in driver.
- Change one setting at a time and verify readback.
- Verify optional power fades, continuous dimming, effects and startup behavior on your firmware.
- Test TVOC alert settings. Calibration reset changes the sensor's calibration, so run it only intentionally.
- Test clearHubitatStates and both switching directions.
- Enable debug logging only while investigating issues. It turns off after 30 minutes.

Report firmware, Hubitat version and relevant logs with issues. Some Zigbee attributes may be unsupported on older firmware.

Description text logging defaults on for selected state changes. Debug logging defaults off and turns off after 30 minutes. TVOC and lux updates do not generate description info logs.
