# RallyAdvisor button

Firmware for a one-button Bluetooth LE remote. The Android app connects to it directly and resets Odometer 1 on a press.

- **Board:** Pro Micro nRF52840 (nice!nano compatible) with the UF2 bootloader and SoftDevice S140 6.1.1.
- **Wiring:** a normally open button between pin `017` and `GND`.
- **Light:** the board's LED is on while the button is down.

## Build and flash

```
arduino-cli core install adafruit:nrf52 --additional-urls https://adafruit.github.io/arduino-board-index/package_adafruit_index.json
arduino-cli compile -b adafruit:nrf52:feather52840 --output-dir build firmware/ble-button
```

Turn `build/ble-button.ino.hex` into a UF2 file with the package's `tools/uf2conv/uf2conv.py -c -f 0xADA52840`, connect `RST` to `GND` twice quickly, and copy the file to the `NICENANO` drive.

## Protocol

Service `6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4`, characteristic `6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4` (read, notify), two bytes on every change: the number of presses (wraps at 256), then 1 for down or 0 for up.
