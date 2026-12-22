/* Run from the repository root with groovy tests/LightTest.groovy. */
def values = [:]
def radio = [
    command: { cluster, cmd, options, delay, payload ->
        assert delay == 0
        ["write $cluster $cmd $payload".toString()]
    },
    readAttribute: { cluster, attr, options, delay ->
        ["read $cluster $attr".toString(), "delay $delay".toString()]
    },
    parseDescriptionAsMap: { input -> values.frame }
]
def loader = new GroovyClassLoader()
loader.parseClass("package hubitat.device; class HubMultiAction { List frames; HubMultiAction(List f, p) { frames=f } }")
loader.parseClass("package hubitat.device; enum Protocol { ZIGBEE }")
def driver = new GroovyShell(loader, new Binding([
    convertHueToGenericColorName: { h,s -> "test RGB" },
    convertTemperatureToGenericColorName: { k -> "test CT" },
    runIn: { Object... args -> values.timer = args }, now: { 1000L }, runInMillis: { ms, handler, opts -> values.job = opts.data },
    unschedule: { handler -> values.job = null }, sendHubCommand: { action -> values.retry = action.frames },
    zigbee: radio, state: [:], settings: [rgbTransitionSeconds:"2"],
    device: [currentValue: { key -> values[key] }],
    sendEvent: { event -> values[event.name] = event.value },
    descriptionLog: false, debugLog: false, log:[warn:{ msg -> }]
])).parse(new File("31337-Third-Reality-R3.groovy"))

[67,50,33,0,83].each { h ->
    def seq = driver.setColor(hue:h,saturation:100,level:50)
    assert seq[0] == "write 8 4 7F 14 00"
    assert seq[1] == "delay 100"
    assert seq[2].startsWith("write 768 7 ") && seq[2].endsWith("14 00")
    assert seq[3] == "delay 2350"
    assert seq.drop(3).every { it.startsWith("delay") || it.startsWith("read") }
    assert seq.contains("read 768 [3, 4]")
    def bytes = seq[2].split(" ").drop(3).collect { Integer.parseInt(it,16) }
    def x = bytes[0] + 256*bytes[1]
    def y = bytes[2] + 256*bytes[3]
    values.frame = [clusterInt:768,attrInt:3,value:Integer.toHexString(x),additionalAttrs:[[attrInt:4,value:Integer.toHexString(y)]]]
    driver.parse("test")
    assert Math.abs(values.hue-h) <= 1 && values.saturation >= 99
}
values.frame = [clusterInt:768,attrInt:8,value:"01"]
driver.parse("test")
assert values.colorName == "test RGB" && values.color.startsWith("#")
values.frame = [clusterInt:768,attrInt:7,value:"00FA",additionalAttrs:[[attrInt:8,value:"02"]]]
driver.parse("test")
assert values.colorName == "test CT" && values.colorTemperature == 4000
assert driver.setRGB(255,0,0) == driver.setColor(hue:0,saturation:100,level:100)
assert driver.setRGB(0,128,128) == driver.setColor(hue:50,saturation:100,level:50)
assert driver.setRGB(256,0,0) == []
assert driver.setRGB(0,0,0).contains("write 6 0 ")
assert driver.setWhitePreset("Bright White (4000 K)", 35, 1) == driver.setColorTemperature(4000, 35, 1)
assert driver.setWhitePreset("Daylight (5500 K)", 50, 0) == driver.setColorTemperature(5500, 50, 0)
assert driver.setWhitePreset("unknown") == []
assert driver.setColorTemperature(5000, 50, 2).take(3) == ["write 8 4 7F 14 00","delay 100","write 768 10 C8 00 14 00"]
assert driver.setColorWithTransition(67,100,50,0)[2].endsWith("00 00")
assert driver.setColorWithTransition(67,100,50,0.5)[2].endsWith("05 00")
assert driver.off().take(3) == ["write 8 3 ", "delay 100", "write 6 0 "]
def oldJob = values.job
driver.on()
driver.verifyOff(oldJob)
assert !values.retry
assert driver.off().findAll{it.startsWith("write")} == ["write 6 0 "]
values.switch = "on"
driver.state.offReport = 1
driver.verifyOff(values.job)
assert values.retry.first() == "write 6 0 "
values.retry = null
driver.verifyOff(values.job)
assert !values.retry
assert driver.on().first() == "write 6 1 "
assert driver.setLevel(50,0)[0] == "write 8 4 7F 00 00"
assert driver.setLevel(0,0)[0] == "write 6 0 "
assert driver.setColor(hue:0, saturation:100, level:0).first() == "write 8 4 00 14 00"
assert driver.setXY(-0.1,0.5) == []
assert driver.startLevelChange("up")[0] == "write 8 5 00 32"
assert driver.stopLevelChange()[0] == "write 8 3 "
values.frame = [clusterInt:6,attrInt:0,value:"00"]
driver.parse("test")
assert values.switch == "off"
values.frame = [clusterInt:0x0406,attrInt:0,value:"01"]
driver.parse("test")
assert values.motion == "active"
values.frame = [clusterInt:0x042E,attrInt:0,value:"4514F000",encoding:"39"]
driver.parse("test")
assert values.tvoc == 2383 && values.airStatus == "ventilate"
values.frame = [clusterInt:0x042E,attrInt:0xF006,encoding:"20",value:"06"]
driver.parse("test")
assert values.presenceHold == 6 && driver.setPresenceHold(6) == []
values.frame = [clusterInt:0x0400,attrInt:0,value:"2711"]
driver.parse("test")
assert values.illuminance == 10
assert driver.refresh().contains("read 768 [3, 4]")
println "R3 command ordering, timing, color round trips and sensor parsing passed"

driver.settings.r3HueDegrees = true
driver.settings.levelSeconds = "0.4"
driver.settings.rgbTransitionSeconds = "level"
assert driver.setColor(hue:180,saturation:100,level:50) == driver.setRGB(0,128,128)
assert driver.setColorWithTransition(50,100,50,0.4) == driver.setRGB(0,128,128)
assert driver.setRGB(0,128,128).first().endsWith("04 00")
assert driver.setPreviousEffect().last() == "write 3 64 0B 00"
driver.setNextEffect()
assert values.effectName == "None"
assert driver.setNextEffect().last() == "write 768 1 01 11"
assert driver.flashOff().first() == "write 768 1 00 00"
assert driver.flash().last() == "write 3 64 00 00"
def token = driver.state.flashToken
driver.off()
assert !driver.state.flashToken
values.retry = null
driver.flashTick([token:token])
assert !values.retry
values.switch = "off"
values.level = 50
assert driver.flashWhite().size() > 2
driver.restoreFlash([token:driver.state.flashToken])
driver.finishFlash([token:driver.state.flashToken])
assert values.retry.contains("write 6 0 ")
assert driver.flashGreen().size() > 2
driver.on()
assert !driver.state.savedLight
assert values.networkStatus == "online"
driver.state.lastRx = -5400000L
driver.checkActivity()
assert values.networkStatus == "offline"
println "R3 effects, cancellation, activity, hue and timing passed"
