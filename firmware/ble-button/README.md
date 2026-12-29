# RallyAdvisor button

Firmware for a one-button Bluetooth LE remote. The app (Android and iOS) connects to it directly and resets Odometer 1 on a press.

- **Board:** Pro Micro nRF52840 (nice!nano compatible) with the UF2 bootloader and SoftDevice S140 6.1.1.
- **Wiring:** a normally open button between pin `017` and `GND`.
- **Light:** the board's LED is on while the button is down, and blinks three times when the button gets an owner.

## Owner

A button works with one phone only.

- **Bind:** turn on the switch in the app's Liaison settings, start GPS and press the button. A free button can be bound for 20 seconds after a press.
- **Free it again,** for example for a new phone: hold the button while turning the power on, wait until the LED flickers (5 seconds), and let go within 15 seconds.

## Build and flash

```
arduino-cli core install adafruit:nrf52 --additional-urls https://adafruit.github.io/arduino-board-index/package_adafruit_index.json
arduino-cli compile -b adafruit:nrf52:feather52840 --output-dir build firmware/ble-button
```

Turn `build/ble-button.ino.hex` into a UF2 file with the package's `tools/uf2conv/uf2conv.py -c -f 0xADA52840`, connect `RST` to `GND` twice quickly, and copy the file to the `NICENANO` drive.

## Protocol

The advert has the service `6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4` and manufacturer data with the company number `0xFFFF` and five bytes: the state (0 free, 1 free and just pressed, 2 owned) and the first four bytes of the owner's key, or zeros.

| Characteristic | Access | Content |
|---|---|---|
| `6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4` | notify | the number of presses (wraps at 256), then the event: 0 up, 1 down, 2 key accepted, 3 key refused |
| `6b1f0003-3c5e-4c0b-9d57-5a3f7e2ab6c4` | write | the phone's key, 20 random bytes |

The phone turns notifications on, writes its key and waits for event 2 or 3. A free button that was just pressed takes the key as its owner. A phone with another key, or without one for 10 seconds, is disconnected.

The key goes over the air unencrypted when the phone connects. It keeps other riders' phones away; it is not meant to stop an attacker with a radio sniffer.
