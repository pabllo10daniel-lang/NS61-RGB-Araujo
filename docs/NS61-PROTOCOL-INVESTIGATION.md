# NS61 protocol investigation

Date: 2026-12-17
Device: New Sunny NS61 / SDCINNOVATION
USB ID: 36AE:FE61

## Confirmed on the user's physical keyboard

The USB device exposes three interfaces:

- Interface 0: HID boot keyboard, interrupt IN endpoint 0x81, 8-byte max packet.
- Interface 1: HID boot keyboard/consumer interface, interrupt IN endpoint 0x82, 16-byte max packet.
- Interface 2: vendor configuration channel candidate, interrupt IN 0x83 and interrupt OUT 0x03, both 64-byte max packet.

The app successfully exchanged vendor reports on interface 2. The following commands returned matching response headers:

- 0x05 GET_KEYBOARD_CONFIG
- 0x0A GET_LIGHT
- 0x13 GET_KEY_RGB
- 0x16 GET_MODE_DEFAULTS for mode 5 and mode 12

The latest GET_LIGHT response was:

```
AA 0A 0B 00 00 01 00 0B 04 02 03 01 08 FF FF 3C ...
```

According to the SDCX protocol response layout, the current mode byte is response offset 7, which is 0x0B (11). The user's prior reversible test restored the original mode, so this is consistent with the keyboard having returned to its previous global lighting mode.

GET_MODE_DEFAULTS mode 5 returned a valid-looking defaults block. Mode 12 also returned a response. Querying defaults does not prove either mode is implemented as custom on this particular keyboard.

## Upstream protocol research

The independent `parsaj-dev/sdcx-keypad` project documents the SDCX/SDINNOVATION HID protocol, reverse-engineered from the vendor WebHID configurator:

- https://github.com/parsaj-dev/sdcx-keypad
- https://github.com/parsaj-dev/sdcx-keypad/blob/master/docs/PROTOCOL.md
- https://github.com/parsaj-dev/sdcx-keypad/blob/master/docs/DEVICES.md

The protocol document specifies:

- Interface 2 is the vendor configuration channel on the verified reference device.
- Reports are 64 bytes, report ID 0.
- GET_KEY_RGB is sub-command 0x13; RGB bytes begin at response offset 8.
- Bulk per-key RGB write is sub-command 0x12 with a 59-byte command payload length and data beginning at wire offset 8; 56 data bytes are sent per chunk, and every chunk must be acknowledged before the next.
- Single-key RGB write is sub-command 0x14 with payload length 3, little-endian byte offset `key_index * 3`, and RGB at wire offsets 8–10. This single-key command does not provide a read-back response.
- On the reference HCY-K006, mode 5 is Custom and hands per-key colour control to the host. This is not proof that the NS61 uses the same mode mapping.

The upstream project lists 36AE:FE61 as a recognised USB ID, but explicitly classifies it as an unverified layout. It states that only three devices have hardware-verified layouts and that full keyboards on this protocol do not yet have a verified layout. The project intentionally refuses per-key operations when the layout is unknown.

## What the previous app tests establish

- The Android app can communicate with the vendor interface and read global lighting state and the per-key RGB table.
- The v1.4 per-key bulk test used sub-command 0x12 with length 0x06 for a three-byte write. This does not match the upstream documented bulk format (length 59 / 56-byte chunk framing). Its ACK must not be interpreted as proof that RGB bytes were stored.
- The earlier v1.3 test used the documented single-key sub-command 0x14, but no physical key lit during the user's test. Since 0x14 has no ACK, that test did not establish whether the firmware accepted the write.
- The user's read-only RGB table contains 61 addressable RGB slots, but the slot-to-physical-key mapping remains unknown. A table size alone is not a key-layout description.

## Safe next investigation

1. Do not send arbitrary command IDs, bootloader commands, factory reset, or firmware update commands.
2. Keep diagnostics read-only until a model-specific capability/layout description or a reliable vendor configurator trace is available.
3. If another controlled write test is performed, use only the documented 0x14 single-key command, verify the mode state before it, read back the same RGB offset afterward, and restore the original bytes. Do not treat a transport-level send success or unrelated response as a write ACK.
4. Obtain the exact NS61 layout and mode capability data from the vendor WebHID configurator or a real USB trace from the official configurator. The upstream reference layout for a six-key macropad must not be reused for a 61-key keyboard.

## Current conclusion

Transport and read-only command handling are working. The remaining blocker is not USB discovery: it is the missing NS61-specific lighting capability/layout confirmation and the lack of evidence that per-key writes are accepted by this firmware. Physical RGB effects must remain marked as unverified until a write/read-back test and physical key mapping both succeed.


## Follow-up: device database and mode-number distinction

A deeper inspection of the upstream `sdcx/devices.json` and `docs/DEVICES.md` clarifies an important distinction:

- `36AE:FE61` appears in the vendor-derived accepted USB-ID filter. This proves that the vendor WebHID configurator recognises the USB ID; it does not provide a model name, key layout, or mode table for that PID.
- The upstream project documents a different device, `36AE:246F` (G-LRA k6_n1), with thirteen lighting modes and Custom at mode 12. That example demonstrates that mode numbering can vary even within VID 36AE, but it is a six-key keypad and is not evidence that the NS61's mode 12 is Custom.
- The user's NS61 GET_LIGHT response reports current mode 11 (response byte offset 7). This is an additional clue that the firmware exposes a mode range beyond the six-mode HCY-K006 example.
- The NS61's successful GET_MODE_DEFAULTS responses for 5 and 12 only establish that those queries are accepted and return data. They do not prove either mode's semantic name or per-key LED ownership.

Consequently, mode 12 is a hypothesis worth validating against the official configurator's per-device data or a captured official transaction, not a safe assumption to activate automatically. The current app's named mode buttons 0–5 are not a complete representation of the NS61 firmware's reported mode space. Do not expose unverified labels for modes 6–20.

## Next evidence to obtain

The most decisive external evidence is the official SDCX WebHID configurator's per-device configuration after it identifies this exact keyboard. A capture should include the model/profile metadata and the sequence used when the user selects its Custom/per-key colour mode. If the official site offers a matching device profile, capture only the configuration traffic for that operation; do not capture or replay firmware-update or bootloader traffic. The app should then mirror the exact mode identifier and transaction framing, and verify the RGB table by read-back before any animation engine is enabled.


## Follow-up: full read-only mode scan from the NS61 (v1.6)

The user ran the v1.6 diagnostic on the physical keyboard. All 21 GET_MODE_DEFAULTS queries (0–20) returned matching 0xAA/0x16 response headers. No mode was activated during this scan.

Observed parameter bytes (response offsets 8–15):

| Mode | Bytes 8–15 |
|---:|---|
| 0 | 00 00 00 00 01 00 00 00 |
| 1 | 03 00 00 00 08 16 FF BF |
| 2 | 00 00 00 01 FF 00 FF 00 |
| 3 | 01 04 00 01 FF 16 FF 3F |
| 4 | 04 00 00 00 08 00 FF BF |
| 5 | 03 00 00 01 01 FF BF 00 |
| 6–8 | 04 02 03 00 08 FF FF 3C |
| 9 | 04 02 03 01 04 FF FF 3C |
| 10–16 | 04 02 03 00 08 FF FF 3C |
| 17 | 88 03 10 00 56 20 C2 B1 |
| 18 | D0 C4 44 00 C6 8E 2B 72 |
| 19 | 04 50 8A 00 99 B5 21 86 |
| 20 | 0D 5F DD 00 DF 03 9F 1A |

Interpretation is intentionally limited: modes 6–8 and 10–16 return identical defaults, while 9 differs in two parameter bytes. Modes 17–20 return distinct opaque values; without the vendor's schema, these must not be decoded as names, colors, or capabilities. The scan confirms that the firmware accepts queries for IDs 0–20; it does not confirm that all are selectable lighting effects.

The current GET_LIGHT state remains mode 11. The GET_KEY_RGB table response reports a 0x3A (58-byte) payload and begins with repeated RGB data at the shown offsets; this is not sufficient to infer physical key order or prove write support.

### Updated next step

Do not activate any scanned IDs based only on these defaults. Obtain the official SDCX WebHID profile/transaction for the exact 36AE:FE61 device, or compare GET_LIGHT and GET_KEY_RGB before and after a single reversible change made through the official configurator. Keep arbitrary per-key writes disabled until the model-specific key index map and Custom-mode transition are established.


## Follow-up: v1.7 protocol correction

Source review of the app found a concrete defect in the former per-key bulk writer: it sent sub-command 0x12 with length 0x06 and only three RGB bytes. The SDCX protocol reference specifies a bulk RGB frame with up to 56 data bytes beginning at wire offset 8, length 59 for a full chunk, and an ACK consumed before sending the next chunk. The last chunk uses its actual data length plus 3. A matching ACK alone is not a read-back verification.

The v1.7 implementation now:
- Builds the 183-byte NS61 RGB table into four sequential chunks (56 + 56 + 56 + 15 bytes), with lengths 59, 59, 59, and 18.
- Waits for a matching 0xAA 0x12 response after every chunk.
- Reads the full table again and compares all 183 bytes.
- Offers a same-data validation operation that rewrites the existing table unchanged and verifies it.
- Makes the per-index test start from the saved complete table and rewrite the complete table, so neighbouring bytes and the previous test index are preserved.
- Does not switch to mode 5 during test preparation. The mode selector no longer labels mode 5 as Custom; the NS61's Custom mode remains unknown.
- Restores the original RGB table and checks that the original light configuration remained unchanged, instead of forcing a guessed mode during restoration.

This corrects protocol framing in source code, but does not yet establish physical key mapping or which NS61 mode hands LED ownership to the host. The new same-data validation is the next Android-only test. A successful table read-back proves storage/transport acceptance; it does not by itself prove that a physical LED can be controlled by index.
