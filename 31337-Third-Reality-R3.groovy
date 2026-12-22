/**
 * ThirdReality Smart Presence Sensor R3 Codex
 * Version 3.13.37_03
 * Independent Hubitat driver for 3RPL01084Z.
 * Protocol reference: Zigbee2MQTT third_reality device definition.
 * Developed with OpenAI Codex. Beta hardware validation is ongoing.
 */
metadata {
    definition(name: "ThirdReality Smart Presence Sensor R3 Codex", namespace: "chafedbm", author: "Codex") {
        capability "Sensor"
        capability "Actuator"
        capability "MotionSensor"
        capability "IlluminanceMeasurement"
        capability "Switch"
        capability "Switch Level"
        capability "ColorControl"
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
            options: ["0": "Instant", "0.5": "0.5 s", "1": "1 s", "1.5": "1.5 s", "2": "2 s", "5": "5 s"], defaultValue: "1"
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

private List queueRead(Integer cluster, Integer attr, Boolean manufacturer = false) {
    def result = manufacturer ?
        zigbee.readAttribute(cluster, attr, [mfgCode: "0x1407"]) :
        zigbee.readAttribute(cluster, attr)
    return [result, "delay 250"].flatten().findAll { it != null }
}

def readHardwareSettings() {
    List commands = []
    settingsTable().keySet().each { id -> commands.addAll(queueRead(0x042E, id as Integer, true)) }
    return commands
}

def refresh() {
    emitValue("driverVersion", "3.13.37_03")
    List commands = []
    [[0x0006, 0], [0x0008, 0], [0x0300, 0], [0x0300, 1],
     [0x0300, 3], [0x0300, 4], [0x0300, 7], [0x0300, 8], [0x0300, 0x4010], [0x0006, 0x4003], [0x0400, 0], [0x0406, 0], [0x042E, 0]].each { pair ->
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

def parse(String message) {
    if (debugLog) log.debug "RX raw: " + message
    if (!message || message.startsWith("catchall")) return
    Map frame = zigbee.parseDescriptionAsMap(message)
    if (debugLog) log.debug "RX parsed: " + frame
    if (frame?.clusterInt == null || frame.attrInt == null || frame.value == null) return
    Integer cluster = frame.clusterInt as Integer
    Integer attr = frame.attrInt as Integer
    Long raw = unsignedHex(frame.value)
    if (raw == null) return

    if (cluster == 0x042E && settingsTable().containsKey(attr)) {
        Map spec = settingsTable()[attr]
        String expected = spec.type == 0x21 ? "21" : "20"
        if (frame.encoding != expected || raw < spec.low || raw > spec.high) {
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
            if (attr == 0 && raw < 0xFFFFL)
                emitValue("illuminance", raw == 0 ? 0 : Math.round(Math.pow(10, (raw - 1) / 10000.0d)), "lx")
            break
        case 0x0006:
            if (attr == 0) emitValue("switch", raw == 0 ? "off" : "on")
            if (attr == 0x4003) {
                Map modes = [(0): "off", (1): "on", (2): "toggle", (255): "previous"]
                if (modes[raw.intValue()]) emitValue("powerOnBehavior", modes[raw.intValue()])
            }
            break
        case 0x0008:
            if (attr == 0 && raw <= 254) emitValue("level", Math.round(raw * 100.0d / 254), "%")
            break
        case 0x0300:
            if (attr == 0 && raw <= 254) emitValue("hue", Math.round(raw * 100.0d / 254), "%")
            if (attr == 1 && raw <= 254) emitValue("saturation", Math.round(raw * 100.0d / 254), "%")
            if (attr == 3 && raw <= 0xFEFFL) { state.lastX = raw; emitValue("colorX", raw / 65536.0d); updateHueFromXY() }
            if (attr == 4 && raw <= 0xFEFFL) { state.lastY = raw; emitValue("colorY", raw / 65536.0d); updateHueFromXY() }
            if (attr == 0x4010 && raw <= 65535L) emitValue("startupColorMired", raw)
            if (attr == 7 && raw >= 1 && raw < 0xFFFFL)
                emitValue("colorTemperature", Math.round(1000000.0d / raw), "K")
            if (attr == 8 && raw <= 2) emitValue("colorMode", raw == 2 ? "CT" : "RGB")
            break
        case 0x042E:
            if (attr == 0 && raw < 0xFFFFFFFFL) {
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
private List lightCommand(Integer cluster, Integer command, String payload, List reads) {
    List result = [zigbee.command(cluster, command, payload)].flatten()
    result.add("delay 500")
    reads.each { pair -> result.addAll(queueRead(pair[0] as Integer, pair[1] as Integer)) }
    return result
}
def on() { return [zigbee.on(), "delay 250", queueRead(0x0006, 0)].flatten() }
def off() { return [zigbee.off(), "delay 250", queueRead(0x0006, 0)].flatten() }
def setLevel(value, rate = null) {
    Integer level = Math.max(0, Math.min(100, value as Integer))
    Integer raw = Math.round(level * 254.0d / 100) as Integer
    Integer duration = rate == null ? 10 : Math.max(0, Math.min(65535, ((rate as BigDecimal) * 10).intValue()))
    return lightCommand(0x0008, 0x04, String.format("%02X ", raw) + little16(duration), [[0x0008, 0], [0x0006, 0]])
}
private Double linearChannel(Double v) {
    return v > 0.04045d ? Math.pow((v + 0.055d) / 1.055d, 2.4d) : v / 12.92d
}
def setColor(Map color) {
    if (color?.hue == null || color?.saturation == null) return []
    Double hue = Math.max(0d, Math.min(100d, color.hue as Double)) * 3.6d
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
    Double r = linearChannel((rgb[0] as Double) + m)
    Double g = linearChannel((rgb[1] as Double) + m)
    Double b = linearChannel((rgb[2] as Double) + m)
    Double xx = 0.4124d*r + 0.3576d*g + 0.1805d*b
    Double yy = 0.2126d*r + 0.7152d*g + 0.0722d*b
    Double zz = 0.0193d*r + 0.1192d*g + 0.9505d*b
    Double total = xx + yy + zz
    List commands = setXY(xx / total, yy / total)
    if (color.level != null) commands.addAll(setLevel(color.level))
    return commands
}

def setHue(value) { return setColor([hue: value, saturation: device.currentValue("saturation") ?: 100]) }
def setSaturation(value) { return setColor([hue: device.currentValue("hue") ?: 0, saturation: value]) }
def setColorTemperature(value, rate = null, level = null) {
    Integer kelvin = value as Integer
    if (kelvin < 2000 || kelvin > 6493) { log.warn "Temperature outside 2000ÃƒÂ¢Ã¢â€šÂ¬Ã¢â‚¬Å“6493 K"; return [] }
    Integer mired = Math.max(154, Math.min(500, Math.round(1000000.0d / kelvin) as Integer))
    Integer duration = rate == null ? 10 : Math.max(0, Math.min(65535, ((rate as BigDecimal) * 10).intValue()))
    List result = lightCommand(0x0300, 0x0A, little16(mired) + " " + little16(duration), [[0x0300, 7], [0x0300, 8]])
    if (level != null) result.addAll(setLevel(level, rate))
    return result
}
def clearHubitatStates() {
    // Clear stored state/atomicState and current attribute values on the hub.
    deleteAllStates()
    deleteAllCurrentStates()
    log.info "Cleared stored and current Hubitat states for this device"
}

def installed() { emitValue("driverVersion", "3.13.37_03") }
def updated() {
    emitValue("driverVersion", "3.13.37_03")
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
private Integer rgbTransitionTenths() {
    try {
        BigDecimal seconds = new BigDecimal((settings?.rgbTransitionSeconds ?: "1").toString())
        return Math.max(0, Math.min(65535, (seconds * 10).intValue()))
    } catch (Exception ignored) { return 10 }
}
def setXY(x, y) {
    Double cx
    Double cy
    try {
        cx = Double.valueOf(x.toString())
        cy = Double.valueOf(y.toString())
    } catch (Exception ignored) { return [] }
    if (!Double.isFinite(cx) || !Double.isFinite(cy) || cx <= 0 || cy <= 0 || cx + cy > 1) return []
    Integer rx = Math.min(0xFEFF, Math.round(cx * 65536) as Integer)
    Integer ry = Math.min(0xFEFF, Math.round(cy * 65536) as Integer)
    return lightCommand(0x0300, 0x07, little16(rx) + " " + little16(ry) + " " + little16(rgbTransitionTenths()), [[0x0300, 3], [0x0300, 4]])
}
def runLightEffect(String effect) {
    Map identify = [blink: 0, breathe: 1, okay: 2, channel_change: 11, finish_effect: 254, stop_effect: 255]
    if (identify.containsKey(effect))
        return zigbee.command(0x0003, 0x40, String.format("%02X 00", identify[effect] as Integer))
    if (effect == "colorloop") return zigbee.command(0x0300, 0x01, "01 11")
    if (effect == "stop_colorloop") return zigbee.command(0x0300, 0x01, "00 00")
    return []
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
    if (d > 0.00001d) {
        if (hi == r) hue = ((g-b)/d) % 6d
        else if (hi == g) hue = (b-r)/d + 2d
        else hue = (r-g)/d + 4d
        if (hue < 0) hue += 6d
    }
    emitValue("hue", Math.round(hue / 6d * 100d), "%")
    emitValue("saturation", Math.round(hi == 0 ? 0d : d/hi*100d), "%")
}
