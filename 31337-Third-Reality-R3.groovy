/**
 * ThirdReality Smart Presence Sensor R3 Codex
 * Version 3.13.37_05
 * Independent Hubitat driver for 3RPL01084Z.
 * Protocol reference: Zigbee2MQTT third_reality device definition.
 * Developed with OpenAI Codex. Beta hardware validation is ongoing.
 */
metadata {
    definition(name: "ThirdReality Smart Presence Sensor R3 Codex", namespace: "chafedbm", author: "Codex", singleThreaded: true,
        importUrl: "https://raw.githubusercontent.com/chafedbm/hubitat-third-reality-r3/main/31337-Third-Reality-R3.groovy") {
        capability "Sensor"
        capability "Actuator"
        capability "MotionSensor"
        capability "IlluminanceMeasurement"
        capability "Switch"
        capability "Switch Level"
        capability "ColorControl"
        capability "ChangeLevel"
        capability "ColorMode"
        capability "Light"
        capability "LightEffects"
        attribute "effect", "string"
        attribute "networkStatus", "enum", ["online","offline","unknown"]
        command "flash"
        command "flashOnce"
        command "flashOff"
        command "flashWhite"
        command "flashGreen"
        command "readLightState"
        command "setWhitePreset", [[name:"White preset", type:"ENUM", constraints: whitePresets().keySet().toList()],
            [name:"Level (%)", type:"NUMBER"], [name:"Seconds", type:"NUMBER"]]
        command "setRGB", [[name:"Red (0-255)", type:"NUMBER"], [name:"Green (0-255)", type:"NUMBER"], [name:"Blue (0-255)", type:"NUMBER"]]
        command "setColorWithTransition", [[name:"Hue (0-100)", type:"NUMBER"], [name:"Saturation (0-100)", type:"NUMBER"],
            [name:"Level (0-100)", type:"NUMBER"], [name:"Seconds", type:"NUMBER"]]
        capability "ColorTemperature"
        capability "Refresh"
        capability "Configuration"
        attribute "presenceDistance", "number"
        attribute "motionSensitivity", "number"
        attribute "presenceSensitivity", "number"
        attribute "presenceHold", "number"
        attribute "tvoc", "number"
        attribute "tvocAlertThreshold", "number"
        attribute "tvocAlertEnabled", "enum", ["on", "off"]
        attribute "driverVersion", "string"
        attribute "colorX", "number"
        attribute "colorY", "number"
        attribute "powerOnBehavior", "enum", ["off", "on", "toggle", "previous"]
        attribute "startupColorMired", "number"
        attribute "tvocCalibrationValue", "number"
        command "setPowerOnBehavior", [[name: "behavior", type: "ENUM", constraints: ["off", "on", "toggle", "previous"]]]
        command "setStartupColorMired", [[name: "mired", type: "NUMBER"]]
        command "setXY", [[name: "x", type: "NUMBER"], [name: "y", type: "NUMBER"]]
        command "runLightEffect", [[name: "effect", type: "ENUM", constraints: ["blink", "breathe", "okay", "channel_change", "finish_effect", "stop_effect", "colorloop", "stop_colorloop"]]]
        attribute "airStatus", "enum", ["good", "ventilate", "warning", "danger"]
        command "readHardwareSettings"
        command "setPresenceDistance", [[name: "meters", type: "NUMBER"]]
        command "setMotionSensitivity", [[name: "level", type: "NUMBER"]]
        command "setPresenceSensitivity", [[name: "level", type: "NUMBER"]]
        command "setPresenceHold", [[name: "level", type: "NUMBER"]]
        command "setTvocThreshold", [[name: "ppb", type: "NUMBER"]]
        command "setTvocAlert", [[name: "enabled", type: "ENUM", constraints: ["on", "off"]]]
        command "resetTvocCalibration"
        command "clearHubitatStates"
    }
    preferences {
        input name: "rgbTransitionSeconds", type: "enum", title: "RGB transition time",
            options: ["level":"Use level transition time", "0.2":"200 ms", "0.4":"400 ms", "0": "Instant", "0.5": "0.5 s", "1": "1 s", "1.5": "1.5 s", "2": "2 s", "5": "5 s"], defaultValue: "1"
        input name: "levelSeconds", type: "enum", title: "Level transition time",
            options: ["0.2":"200 ms", "0.4":"400 ms", "0":"Instant", "0.5":"0.5 s", "1":"1 s", "2":"2 s", "5":"5 s"], defaultValue: "1"
        input name: "ctSeconds", type: "enum", title: "Color temperature transition time",
            options: ["level":"Use level transition time", "0.2":"200 ms", "0.4":"400 ms", "0":"Instant", "0.5":"0.5 s", "1":"1 s", "2":"2 s", "5":"5 s"], defaultValue: "1"
        input name: "onSeconds", type: "enum", title: "On transition time",
            options: ["0.2":"200 ms", "0.4":"400 ms", "0":"Native On", "0.5":"0.5 s", "1":"1 s", "2":"2 s", "5":"5 s"], defaultValue: "0"
        input name: "offSeconds", type: "enum", title: "Off transition time",
            options: ["0.2":"200 ms", "0.4":"400 ms", "0":"Native Off", "0.5":"0.5 s", "1":"1 s", "2":"2 s", "5":"5 s"], defaultValue: "0"
        input name: "r3MinimumLevel", type: "number", title: "Minimum nonzero level (%)", range: "1..100", defaultValue: 1
        input name: "rampRate", type: "enum", title: "Start level change rate",
            options: ["25":"Slow", "50":"Medium", "100":"Fast"], defaultValue: "50"
        input name: "luxDelta", type: "number", title: "Minimum change to publish (lux)", range: "1..65535", defaultValue: 1
        input name: "r3HueDegrees", type: "bool", title: "Use hue in degrees (0-360 instead of 0-100)",
            description: "Changes Set Color, Set Hue and hue reports. Leave off for standard Rule Machine colors.", defaultValue: false
        input name: "debugLog", type: "bool", title: "Debug logging", defaultValue: false
        input name: "descriptionLog", type: "bool", title: "Description text logging", defaultValue: true
    }
}

private Map settingsTable() {
    return [
        (0xF001): [name: "tvocCalibrationValue", low: 0, high: 255, type: 0x20],
        (0xF002): [name: "presenceDistance", low: 1, high: 6, type: 0x20],
        (0xF004): [name: "motionSensitivity", low: 0, high: 20, type: 0x20],
        (0xF005): [name: "presenceSensitivity", low: 0, high: 20, type: 0x20],
        (0xF006): [name: "presenceHold", low: 1, high: 4, type: 0x20],
        (0xF003): [name: "tvocAlertThreshold", low: 3000, high: 50000, type: 0x21],
        (0xF007): [name: "tvocAlertEnabled", low: 0, high: 1, type: 0x20]
    ]
}

private List queueRead(Integer cluster, Object attr, Boolean manufacturer = false) {
    Map options = manufacturer ? [mfgCode: "0x1407"] : [:]
    return [zigbee.readAttribute(cluster, attr, options, 200)].flatten()
}

def readLightState() {
    publishOptions()
    emitValue("driverVersion", "3.13.37_05")
    return queueRead(6, 0) + queueRead(8, 0) + queueRead(0x0300, [3, 4]) +
        queueRead(0x0300, 7) + queueRead(0x0300, 8)
}

def readHardwareSettings() {
    List commands = []
    settingsTable().keySet().each { id -> commands.addAll(queueRead(0x042E, id as Integer, true)) }
    return commands
}

def refresh() {
    List commands = readLightState()
    [[0x0300, 0x4010], [0x0006, 0x4003], [0x0400, 0], [0x0406, 0], [0x042E, 0]].each { pair ->
        commands.addAll(queueRead(pair[0] as Integer, pair[1] as Integer))
    }
    commands.addAll(readHardwareSettings())
    return commands
}

def configure() {
    List commands = []
    [0x0406, 0x0400, 0x0006, 0x0008, 0x0300, 0x042E].each { cluster ->
        commands.add("zdo bind 0x" + device.deviceNetworkId + " 0x" + device.endpointId +
            " 0x01 0x" + String.format("%04X", cluster) + " {" + device.zigbeeId + "} {}")
        commands.add("delay 250")
    }
    commands.addAll([zigbee.configureReporting(0x0406, 0, 0x18, 0, 3600, null)].flatten())
    commands.addAll([zigbee.configureReporting(0x0400, 0, 0x21, 30, 300, 50)].flatten())
    commands.addAll(refresh())
    return commands
}

private void emitValue(String name, Object value, String unit = null) {
    if (value == null) return
    if (device.currentValue(name)?.toString() == value.toString()) return
    Map event = [name: name, value: value]
    if (unit != null) event.unit = unit
    if (descriptionLog && name in ["motion", "switch", "level", "colorTemperature", "presenceDistance",
            "motionSensitivity", "presenceSensitivity", "presenceHold", "tvocAlertEnabled", "tvocAlertThreshold"]) {
        String text = device.displayName + " " + name + " is " + value + (unit ? " " + unit : "")
        event.descriptionText = text
        log.info text
    }
    sendEvent(event)
}

private Long unsignedHex(Object raw) {
    try { return Long.parseLong(raw.toString(), 16) }
    catch (Exception ignored) { return null }
}

private void reportHue(Double fraction) {
    state.hueFraction = fraction
    if (settings.r3HueDegrees) emitValue("hue", Math.round(fraction * 360d), "deg")
    else emitValue("hue", Math.round(fraction * 100d), "%")
}

private void publishOptions() {
    emitValue("lightEffects", '{"0":"None","1":"Color Loop","2":"Blink","3":"Breathe","4":"Okay","5":"Channel Change"}')
    if (state.effectId == null) markEffect(0)
    if (state.lastRx == null) emitValue("networkStatus","unknown")
}

void checkActivity() {
    if (state.lastRx == null) return
    Long left = (state.lastRx as Long) + 5400000L - now()
    if (left > 0) runIn((left.intdiv(1000) as Integer) + 1, "checkActivity")
    else emitValue("networkStatus","offline")
}

def parse(String message) {
    if (debugLog) log.debug "RX raw: " + message
    if (!message) return
    Map frame = zigbee.parseDescriptionAsMap(message)
    if (debugLog) log.debug "RX parsed: " + frame
    if (frame?.clusterInt == null) return
    if (state.lastRx == null || now() - (state.lastRx as Long) >= 5400000L) {
        publishOptions()
        emitValue("networkStatus","online")
        runIn(5400,"checkActivity")
    }
    state.lastRx = now()
    Integer cluster = frame.clusterInt as Integer
    List attrs = [frame]
    if (frame.additionalAttrs instanceof List) attrs.addAll(frame.additionalAttrs)
    attrs.each { Map item ->
        if (item.attrInt != null && item.value != null) parseAttribute(cluster, item)
    }
    // Wait for both coordinates before recalculating the hue.
    if (cluster == 0x0300 && state.freshX && state.freshY) {
        state.freshX = false
        state.freshY = false
        updateHueFromXY()
    }
    if (cluster == 0x0300 && attrs.any { it.attrInt in [3,4,7,8] }) {
        if (state.lightMode == "CT" && state.whiteKelvin != null) {
            emitValue("colorName", convertTemperatureToGenericColorName(state.whiteKelvin as Integer))
        } else if (state.lightMode == "RGB" && state.rgbName != null) {
            emitValue("colorName", state.rgbName)
            emitValue("color", state.rgbHex)
        }
    }
}

private void parseAttribute(Integer cluster, Map frame) {
    Integer attr = frame.attrInt as Integer
    Long raw = unsignedHex(frame.value)
    if (raw == null) return

    if (cluster == 0x042E && settingsTable().containsKey(attr)) {
        Map spec = settingsTable()[attr]
        String expected = spec.type == 0x21 ? "21" : "20"
        if (frame.encoding != expected || raw < spec.low || raw > (attr == 0xF006 ? 6 : spec.high)) {
            log.warn "Unexpected R3 setting response for " + attr
            return
        }
        Object val = attr == 0xF007 ? (raw == 1 ? "on" : "off") : raw
        emitValue(spec.name as String, val)
        Map pending = (state.pending ?: [:]) as Map
        def wanted = pending.remove(attr.toString())
        state.pending = pending
        if (wanted != null && debugLog) log.debug "Readback " + spec.name + " = " + raw + ", requested " + wanted
        if (wanted != null && (wanted as Long) != raw)
            log.warn "R3 write mismatch for " + spec.name + ": requested " + wanted + ", got " + raw
        return
    }
    switch (cluster) {
        case 0x0406:
            if (attr == 0) emitValue("motion", (raw & 1L) ? "active" : "inactive")
            break
        case 0x0400:
            if (attr == 0 && raw < 0xFFFFL) {
                Long lux = raw == 0 ? 0L : Math.round(Math.pow(10, (raw - 1) / 10000.0d))
                def previous = device.currentValue("illuminance")
                if (previous == null || Math.abs(lux - (previous as Long)) >= ((settings.luxDelta ?: 1) as Integer))
                    emitValue("illuminance", lux, "lx")
            }
            break
        case 0x0006:
            if (attr == 0 && raw <= 1) {
                if (state.offCheckAt && now() >= (state.offCheckAt as Long)) state.offReport = raw
                emitValue("switch", raw == 0 ? "off" : "on")
            }
            if (attr == 0x4003) {
                Map modes = [(0): "off", (1): "on", (2): "toggle", (255): "previous"]
                if (modes[raw.intValue()]) emitValue("powerOnBehavior", modes[raw.intValue()])
            }
            break
        case 0x0008:
            if (attr == 0 && raw <= 254) {
                Integer level = raw == 0 ? 0 : Math.max(1, Math.round(raw * 100.0d / 254) as Integer)
                if (level > 0 && !state.fadingOff) state.lastLevel = level
                emitValue("level", level, "%")
            }
            break
        case 0x0300:
            if (attr == 0 && raw <= 254) reportHue(raw / 254.0d)
            if (attr == 1 && raw <= 254) emitValue("saturation", Math.round(raw * 100.0d / 254), "%")
            if (attr == 3 && raw <= 0xFEFFL) { state.lastX = raw; state.freshX = true; emitValue("colorX", raw / 65536.0d) }
            if (attr == 4 && raw <= 0xFEFFL) { state.lastY = raw; state.freshY = true; emitValue("colorY", raw / 65536.0d) }
            if (attr == 0x4010 && raw <= 65535L) emitValue("startupColorMired", raw)
            if (attr == 7 && raw >= 154 && raw <= 500) {
                state.whiteKelvin = Math.round(1000000.0d / raw) as Integer
                emitValue("colorTemperature", state.whiteKelvin, "K")
            }
            if (attr == 8 && raw <= 2) {
                state.lightMode = raw == 2 ? "CT" : "RGB"
                emitValue("colorMode", state.lightMode)
            }
            break
        case 0x042E:
            if (attr == 0 && raw < 0xFFFFFFFFL && frame.encoding in ["39", "23", "21"]) {
                Long ppb = raw
                if (frame.encoding == "39") {
                    float f = Float.intBitsToFloat(raw.intValue())
                    if (Float.isNaN(f) || Float.isInfinite(f) || f < 0) return
                    ppb = Math.round(f) as Long
                }
                emitValue("tvoc", ppb, "ppb")
                emitValue("airStatus", ppb <= 2000 ? "good" : ppb <= 4000 ? "ventilate" : ppb <= 6000 ? "warning" : "danger")
            }
            break
    }
}

private List changeSetting(Integer id, Object requested) {
    Map spec = settingsTable()[id]
    if (debugLog) log.debug "Requested setting " + spec.name + " = " + requested
    Integer val
    try { val = Integer.valueOf(requested.toString()) }
    catch (Exception ignored) { log.warn "Expected a whole number"; return [] }
    if (val < spec.low || val > spec.high) { log.warn "Value outside supported range"; return [] }
    Map pending = (state.pending ?: [:]) as Map
    pending[id.toString()] = val
    state.pending = pending
    if (debugLog) log.debug "TX manufacturer write " + String.format("0x%04X", id) + " type " + spec.type + " value " + val
    List commands = [zigbee.writeAttribute(0x042E, id, spec.type as Integer, val, [mfgCode: "0x1407"])].flatten()
    commands.add("delay 500")
    commands.addAll(queueRead(0x042E, id, true))
    return commands
}
def setPresenceDistance(v) { changeSetting(0xF002, v) }
def setMotionSensitivity(v) { changeSetting(0xF004, v) }
def setPresenceSensitivity(v) { changeSetting(0xF005, v) }
def setPresenceHold(v) { changeSetting(0xF006, v) }
def setTvocThreshold(v) { changeSetting(0xF003, v) }
def setTvocAlert(String v) {
    if (!(v in ["on", "off"])) return []
    return changeSetting(0xF007, v == "on" ? 1 : 0)
}
def resetTvocCalibration() {
    log.warn "Requesting TVOC calibration reset"
    return zigbee.writeAttribute(0x042E, 0xF001, 0x20, 1, [mfgCode: "0x1407"])
}

private String little16(Integer value) {
    return String.format("%02X %02X", value & 255, (value >> 8) & 255)
}
private Integer tenths(Object seconds, Object fallback) {
    def defaultTime = fallback == "level" ? settings.levelSeconds : fallback
    BigDecimal n = (seconds == null ? (defaultTime == null ? 1 : defaultTime) : seconds) as BigDecimal
    return Math.round(Math.max(0d, Math.min(6553.4d, n.doubleValue())) * 10d) as Integer
}

// Only the first frame in a batch can supply power. No delayed level-with-on/off
// after reads, ever. All reporting comes from the R3.
private List lightWrite(Integer cluster, Integer command, String payload = "") {
    List frames = [zigbee.command(cluster, command, [:], 0, payload)].flatten()
    if (debugLog) log.debug "R3 TX " + frames
    return frames
}

private void cancelOffCheck() {
    cancelFlashJobs()
    if (state.offCheckAt != null) {
        unschedule("verifyOff")
        state.remove("offCheckAt")
        state.remove("offReport")
    }
}

// Some R3s stop a running level ramp on the first Off and remain powered.
// Retry once only on a fresh on report, unless superseded by another command.
void verifyOff(Map data) {
    if (state.offCheckAt == null || data?.at != state.offCheckAt) return
    def reported = state.remove("offReport")
    state.remove("offCheckAt")
    if (reported != 1 || device.currentValue("switch") != "on") return
    if (debugLog) log.debug "R3 still on after Off, retrying once"
    List frames = lightWrite(6, 0) + afterLight(0)
    sendHubCommand(new hubitat.device.HubMultiAction(frames, hubitat.device.Protocol.ZIGBEE))
}

private List levelWrite(Object value, Integer duration) {
    cancelOffCheck()
    Integer level = Math.max(0, Math.min(100, value as Integer))
    if (level > 0) level = Math.max(level, Math.min(100, (settings.r3MinimumLevel ?: 1) as Integer))
    state.fadingOff = level == 0
    if (level == 0) {
        Long at = now() + duration * 100 + 200
        state.offCheckAt = at
        runInMillis(duration * 100 + 1100, "verifyOff", [overwrite:true, data:[at:at]])
        if (!duration) {
            if ((state.rampUntil ?: 0L) > now()) {
                state.remove("rampUntil")
                return lightWrite(8, 3) + ["delay 100"] + lightWrite(6, 0)
            }
            return lightWrite(6, 0)
        }
    }
    state.rampUntil = duration ? now() + duration * 100 + 100 : 0L
    Integer raw = Math.round(level * 254.0d / 100) as Integer
    return lightWrite(8, 4, String.format("%02X ", raw) + little16(duration))
}

private List afterLight(Integer duration, List colorAttrs = []) {
    List result = ["delay " + (duration * 100 + 350)]
    result.addAll(queueRead(6, 0))
    result.addAll(queueRead(8, 0))
    if (colorAttrs) {
        result.addAll(queueRead(0x0300, colorAttrs))
        result.addAll(queueRead(0x0300, 8))
    }
    return result
}

def on() {
    cancelOffCheck()
    state.fadingOff = false
    Integer duration = tenths(settings.onSeconds, 0)
    if (!duration) return lightWrite(6, 1) + afterLight(0)
    return levelWrite(state.lastLevel ?: device.currentValue("level") ?: 100, duration) + afterLight(duration)
}

def off() {
    Integer duration = tenths(settings.offSeconds, 0)
    def level = device.currentValue("level")
    if (!state.fadingOff && level && (level as Integer) > 0) state.lastLevel = level
    List stop = state.effectId ? stopEffects() : []
    return stop + levelWrite(0, duration) + afterLight(duration)
}

def setLevel(value, rate = null) {
    Integer duration = tenths(rate, settings.levelSeconds ?: 1)
    return levelWrite(value, duration) + afterLight(duration)
}

def startLevelChange(String direction) {
    if (!(direction in ["up", "down"])) return []
    state.fadingOff = false
    cancelOffCheck()
    state.rampUntil = now() + 12000L
    Integer rate = (settings.rampRate ?: "50") as Integer
    return lightWrite(8, 5, String.format("%02X %02X", direction == "up" ? 0 : 1, rate))
}

def stopLevelChange() {
    state.remove("rampUntil")
    return lightWrite(8, 3) + afterLight(0)
}

private List applyColor(Integer command, String target, Integer duration, Object level) {
    List frames = []
    if (level != null) {
        if ((level as Integer) <= 0) return setLevel(0, duration / 10.0d)
        frames.addAll(levelWrite(level, duration))
        frames.add("delay 100")
    } else {
        Boolean needsOn = state.fadingOff || device.currentValue("switch") != "on"
        cancelOffCheck()
        state.fadingOff = false
        if (needsOn) {
            frames.addAll(lightWrite(6, 1))
            frames.add("delay 100")
        }
    }
    frames.addAll(lightWrite(0x0300, command, target + " " + little16(duration)))
    frames.addAll(afterLight(duration, command == 7 ? [3, 4] : [7]))
    return frames
}

def setColorWithTransition(hue, saturation, level, seconds) {
    return setColor([hue:settings.r3HueDegrees ? (hue as Double)*3.6d : hue, saturation:saturation, level:level, rate:seconds])
}

private Double linearChannel(Double v) {
    return v > 0.04045d ? Math.pow((v + 0.055d) / 1.055d, 2.4d) : v / 12.92d
}
def setColor(Map color) {
    if (color?.hue == null || color?.saturation == null) return []
    Double hue = settings.r3HueDegrees ? Math.max(0d, Math.min(360d, color.hue as Double)) :
        Math.max(0d, Math.min(100d, color.hue as Double)) * 3.6d
    Double sat = Math.max(0d, Math.min(100d, color.saturation as Double)) / 100d
    Double c = sat
    Double q = c * (1d - Math.abs((hue / 60d) % 2d - 1d))
    Double m = 1d - c
    List rgb
    int sector = ((hue / 60d) as Integer) % 6
    switch (sector) {
        case 0: rgb = [c,q,0d]; break
        case 1: rgb = [q,c,0d]; break
        case 2: rgb = [0d,c,q]; break
        case 3: rgb = [0d,q,c]; break
        case 4: rgb = [q,0d,c]; break
        default: rgb = [c,0d,q]
    }
    return rgbTarget(rgb[0] + m, rgb[1] + m, rgb[2] + m, color.level, color.rate)
}

def setRGB(red, green, blue) {
    List channels
    try { channels = [red, green, blue].collect { Integer.valueOf(it.toString()) } }
    catch (Exception ignored) { log.warn "RGB requires three whole numbers"; return [] }
    if (channels.any { it < 0 || it > 255 }) { log.warn "RGB range is 0-255"; return [] }
    Integer peak = channels.max()
    if (peak == 0) return off()
    Integer level = Math.max(1, Math.round(peak * 100.0d / 255) as Integer)
    Double scale = 1.0d / peak
    return rgbTarget(channels[0] * scale, channels[1] * scale, channels[2] * scale, level, null)
}

private List rgbTarget(Double red, Double green, Double blue, level, rate) {
    Double r = linearChannel(red)
    Double g = linearChannel(green)
    Double b = linearChannel(blue)
    Double xx = 0.4124d*r + 0.3576d*g + 0.1805d*b
    Double yy = 0.2126d*r + 0.7152d*g + 0.0722d*b
    Double zz = 0.0193d*r + 0.1192d*g + 0.9505d*b
    Double total = xx + yy + zz
    return moveXY(xx / total, yy / total, level, rate)
}

def setHue(value) {
    def saturation = device.currentValue("saturation")
    return setColor([hue: value, saturation: saturation == null ? 100 : saturation])
}
def setSaturation(value) { return setColor([hue: device.currentValue("hue") ?: 0, saturation: value]) }

private Map whitePresets() {
    return ["Incandescent (2700 K)":2700, "Soft White (3000 K)":3000, "Warm White (3500 K)":3500,
            "Bright White (4000 K)":4000, "Horizon (5000 K)":5000, "Daylight (5500 K)":5500,
            "Electronic (6000 K)":6000, "Skylight (6500 K)":6500]
}

def setWhitePreset(String preset, level = null, seconds = null) {
    Integer kelvin = whitePresets()[preset]
    if (kelvin == null) return []
    return setColorTemperature(kelvin, level, seconds)
}

def setColorTemperature(value, level = null, transitionTime = null) {
    Integer kelvin = value as Integer
    if (kelvin < 2000 || kelvin > 6500) { log.warn "Temperature outside 2000-6500 K"; return [] }
    Integer mired = Math.max(154, Math.min(500, Math.round(1000000.0d / kelvin) as Integer))
    return applyColor(10, little16(mired), tenths(transitionTime, settings.ctSeconds ?: 1), level)
}
def clearHubitatStates() {
    cancelFlashJobs()
    unschedule("checkActivity")
    // Clear stored state/atomicState and current attribute values on the hub.
    deleteAllStates()
    deleteAllCurrentStates()
    log.info "Cleared stored and current Hubitat states for this device"
}

def installed() { publishOptions(); emitValue("driverVersion", "3.13.37_05") }
def updated() {
    publishOptions()
    if (state.hueFraction != null) reportHue(state.hueFraction as Double)
    emitValue("driverVersion", "3.13.37_05")
    unschedule("disableDebug")
    if (debugLog) runIn(1800, "disableDebug")
}
def disableDebug() { device.updateSetting("debugLog", [value: "false", type: "bool"]) }

private List standardWrite(Integer cluster, Integer attr, Integer type, Integer value) {
    if (debugLog) log.debug "TX standard write cluster " + cluster + " attribute " + attr + " value " + value
    List commands = [zigbee.writeAttribute(cluster, attr, type, value)].flatten()
    commands.add("delay 500")
    commands.addAll(queueRead(cluster, attr))
    return commands
}
def setPowerOnBehavior(String behavior) {
    Map values = [off: 0, on: 1, toggle: 2, previous: 255]
    if (!values.containsKey(behavior)) return []
    return standardWrite(0x0006, 0x4003, 0x30, values[behavior] as Integer)
}
def setStartupColorMired(value) {
    Integer mired
    try { mired = Integer.valueOf(value.toString()) } catch (Exception ignored) { return [] }
    if ((mired < 154 || mired > 500) && mired != 65535) return []
    return standardWrite(0x0300, 0x4010, 0x21, mired)
}
def setXY(x, y) { return moveXY(x, y, null, null) }

private List moveXY(x, y, level, seconds) {
    Double cx
    Double cy
    try {
        cx = Double.valueOf(x.toString())
        cy = Double.valueOf(y.toString())
    } catch (Exception ignored) { return [] }
    if (!Double.isFinite(cx) || !Double.isFinite(cy) || cx <= 0 || cy <= 0 || cx + cy > 1) return []
    Integer rx = Math.min(0xFEFF, Math.round(cx * 65536) as Integer)
    Integer ry = Math.min(0xFEFF, Math.round(cy * 65536) as Integer)
    return applyColor(7, little16(rx) + " " + little16(ry), tenths(seconds, settings.rgbTransitionSeconds ?: 1), level)
}

// Hubitat effect attributes track requests. The R3 has no readable effect register.
private void markEffect(Integer id) {
    state.effectId = id
    String label = ["None","Color Loop","Blink","Breathe","Okay","Channel Change"][id]
    emitValue("effectName", label)
    emitValue("effect", label.toLowerCase().replace(" ", ""))
}

private void cancelFlashJobs() {
    if (state.flashToken == null) return
    state.remove("flashToken")
    state.remove("savedLight")
    unschedule("flashTick")
    unschedule("restoreFlash")
    unschedule("finishFlash")
}

private void transmit(List frames) {
    if (frames) sendHubCommand(new hubitat.device.HubMultiAction(frames, hubitat.device.Protocol.ZIGBEE))
}

private List identify(Integer id) {
    return lightWrite(3, 64, String.format("%02X 00", id))
}

private List stopEffects() {
    List frames = []
    if (state.effectId == 1) frames.addAll(lightWrite(768, 1, "00 00"))
    else if (state.effectId) frames.addAll(identify(255))
    markEffect(0)
    return frames
}

def setEffect(value) {
    Integer id
    try { id = Integer.valueOf(value.toString()) } catch (Exception ignored) { return [] }
    if (id < 0 || id > 5) return []
    if (id == 0) return flashOff()
    cancelOffCheck()
    List frames = stopEffects()
    markEffect(id)
    if (id == 1) frames.addAll(lightWrite(768, 1, "01 11"))
    else frames.addAll(identify([0,0,0,1,2,11][id] as Integer))
    return frames
}

def setNextEffect() { return setEffect(((state.effectId ?: 0) + 1) % 6) }
def setPreviousEffect() { return setEffect(((state.effectId ?: 0) + 5) % 6) }

def runLightEffect(String effect) {
    if (effect == "stop_colorloop") {
        cancelFlashJobs()
        markEffect(0)
        return lightWrite(768, 1, "00 00")
    }
    if (effect == "finish_effect") {
        if (state.savedLight) return flashOff()
        cancelFlashJobs()
        markEffect(0)
        return identify(254)
    }
    if (effect == "stop_effect") return flashOff()
    return setEffect(["none","colorloop","blink","breathe","okay","channel_change"].indexOf(effect))
}

def flashOnce() { return setEffect(2) }

def flash() {
    List frames = flashOnce()
    state.flashToken = now()
    runIn(2, "flashTick", [data:[token:state.flashToken]])
    return frames
}

void flashTick(Map data) {
    if (!state.flashToken || data.token != state.flashToken) return
    transmit(identify(0))
    runIn(2, "flashTick", [data:data])
}

def flashOff() {
    if (state.savedLight) return restoreFrames()
    cancelFlashJobs()
    if (state.effectId) return stopEffects()
    return identify(255)
}

def flashWhite() { return pulse(255,255,255) }
def flashGreen() { return pulse(0,255,0) }

private List pulse(Integer red, Integer green, Integer blue) {
    Map saved = state.savedLight ?: [power:device.currentValue("switch"), level:device.currentValue("level"),
        mode:device.currentValue("colorMode"), kelvin:device.currentValue("colorTemperature"),
        x:device.currentValue("colorX"), y:device.currentValue("colorY")]
    if (!saved.power || saved.level == null || (saved.mode == "CT" ? !saved.kelvin : (!saved.x || !saved.y))) {
        log.warn "Run Read Light State before a color flash"
        return []
    }
    List frames = stopEffects()
    frames.addAll(rgbTarget(red/255d, green/255d, blue/255d, (saved.level ?: 50), 0))
    state.savedLight = saved
    state.flashToken = now()
    runIn(1, "restoreFlash", [data:[token:state.flashToken]])
    return frames
}

private List restoreFrames() {
    Map saved = state.savedLight
    cancelFlashJobs()
    List frames = saved.mode == "CT" ? setColorTemperature(saved.kelvin, saved.level ?: 50, 0) :
        moveXY(saved.x, saved.y, saved.level ?: 50, 0)
    if (saved.power == "off") {
        state.flashToken = now()
        runInMillis(300, "finishFlash", [data:[token:state.flashToken]])
    }
    return frames
}

void restoreFlash(Map data) {
    if (state.flashToken && data.token == state.flashToken && state.savedLight) transmit(restoreFrames())
}

void finishFlash(Map data) {
    if (state.flashToken && data.token == state.flashToken) transmit(setLevel(0,0))
}

private Double gammaChannel(Double value) {
    Double v = Math.max(0d, Math.min(1d, value))
    return v <= 0.0031308d ? 12.92d * v : 1.055d * Math.pow(v, 1d/2.4d) - 0.055d
}
private void updateHueFromXY() {
    if (state.lastX == null || state.lastY == null) return
    Double x = (state.lastX as Double) / 65536d
    Double y = (state.lastY as Double) / 65536d
    if (y <= 0 || x + y > 1) return
    Double Xv = x / y
    Double Zv = (1d - x - y) / y
    Double r = 3.2406d*Xv - 1.5372d - 0.4986d*Zv
    Double g = -0.9689d*Xv + 1.8758d + 0.0415d*Zv
    Double b = 0.0557d*Xv - 0.2040d + 1.0570d*Zv
    Double scale = Math.max(r, Math.max(g,b))
    if (scale <= 0) return
    r = gammaChannel(r/scale); g = gammaChannel(g/scale); b = gammaChannel(b/scale)
    Double hi = Math.max(r, Math.max(g,b))
    Double lo = Math.min(r, Math.min(g,b))
    Double d = hi-lo
    Double hue = 0d
    if (d > 0.005d) {
        if (hi == r) hue = ((g-b)/d) % 6d
        else if (hi == g) hue = (b-r)/d + 2d
        else hue = (r-g)/d + 4d
        if (hue < 0) hue += 6d
    }
    Integer h = Math.round(hue / 6d * 100d) as Integer
    Integer sat = Math.round(hi == 0 || d <= 0.005d ? 0d : d/hi*100d) as Integer
    reportHue(hue / 6.0d)
    emitValue("saturation", sat, "%")
    state.rgbName = convertHueToGenericColorName(h, sat)
    state.rgbHex = String.format("#%02X%02X%02X", Math.round(r*255) as Integer,
        Math.round(g*255) as Integer, Math.round(b*255) as Integer)
}
