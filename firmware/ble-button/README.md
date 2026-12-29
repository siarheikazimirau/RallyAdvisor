# RallyAdvisor button: build your own

A small Bluetooth button for the handlebar or the steering wheel. A press resets Odometer 1 in RallyAdvisor (Android and iOS), also with another app in front or the screen off. There is no ready-made one to buy: this page is all you need to make it.

## 1. Parts

- **Board:** Pro Micro nRF52840 (nice!nano compatible) with the UF2 bootloader and SoftDevice S140 6.1.1. Both are named in `INFO_UF2.TXT` on the board's drive, see step 3.
- **Button:** any push button that closes while pressed and does not latch. For a motorcycle take a waterproof one, for example a handlebar switch.
- Two wires, a USB-C data cable, a closed plastic case (metal blocks Bluetooth).

## 2. Wiring

One leg of the button goes to pin `017`, the other to `GND`. It does not matter which. No resistor is needed.

Keep the wires short, twist them together and lead them away from the ignition coil. Let them enter the case from below, so that water does not run in along them.

## 3. Firmware

Needs [arduino-cli](https://arduino.github.io/arduino-cli/) and Python 3. In the root folder of this repository:

```
arduino-cli core install adafruit:nrf52 --additional-urls https://adafruit.github.io/arduino-board-index/package_adafruit_index.json
arduino-cli compile -b adafruit:nrf52:feather52840 --output-dir build firmware/ble-button
```

If the last step fails on a Mac or on Linux while packing, set `LC_ALL=en_US.UTF-8` and run it again.

Turn `build/ble-button.ino.hex` into a UF2 file with `uf2conv.py` from the `tools/uf2conv` folder of the installed package:

```
python3 uf2conv.py -c -f 0xADA52840 -o ble-button.uf2 build/ble-button.ino.hex
```

Connect the board over USB and join `RST` to `GND` twice quickly. A drive named `NICENANO` appears. Copy `ble-button.uf2` to it; the board restarts by itself.

Check: the board's LED is on while the button is down, and off when it is up.

## 4. Power

- **From the vehicle:** a 12 V to 5 V USB adapter with a fuse, switched by the ignition, into the board's USB port. Never connect 12 V to the board itself.
- **From a battery:** a single 3.7 V lithium cell on `B+` and `B-`; the board charges it over USB. Check the polarity first.
- **From three AA NiMH cells** in a holder on `B+` and `B-`: never plug in USB while they are connected, because the board would charge them as a lithium cell. Do not use alkaline cells, their voltage is too high.

Only USB power has been tried so far. How long a battery lasts has not been measured.

## 5. Bind it to a phone

A button works with one phone only and ignores all others. Do not pair it in the phone's Bluetooth settings.

1. In RallyAdvisor open the Liaison settings and turn on "Bluetooth button resets Odometer 1". Allow Bluetooth.
2. Start GPS and press the button. The LED blinks three times and the settings say "Button connected". This first press does not reset the odometer, every later one does.

Bind one button at a time: a free button can be bound for 20 seconds after a press.

**To free it,** for example for a new phone: hold the button while turning the power on, wait until the LED flickers (5 seconds), and let go within 15 seconds.

## Protocol

The advert has the service `6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4` and manufacturer data with the company number `0xFFFF` and five bytes: the state (0 free, 1 free and just pressed, 2 owned) and the first four bytes of the owner's key, or zeros.

| Characteristic | Access | Content |
|---|---|---|
| `6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4` | notify | the number of presses (wraps at 256), then the event: 0 up, 1 down, 2 key accepted, 3 key refused |
| `6b1f0003-3c5e-4c0b-9d57-5a3f7e2ab6c4` | write | the phone's key, 20 random bytes |

The phone turns notifications on, writes its key and waits for event 2 or 3. A free button that was just pressed takes the key as its owner. A phone with another key, or without one for 10 seconds, is disconnected.

The key goes over the air unencrypted when the phone connects. It keeps other riders' phones away; it is not meant to stop an attacker with a radio sniffer.
