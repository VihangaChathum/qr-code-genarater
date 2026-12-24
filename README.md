# Midway · offline carnival tickets

Native Android 8+ (API 26 or later), Kotlin, Compose Material 3, Room, Preferences DataStore and ZXing. No account, server or Internet permission. All dates use Asia/Colombo. Money is stored in cents.

## Version 1.5

Project receipts default to **OGF FACE CHRISTMAS CARNIVAL** and **VC CARNIVAL RIDES**. To change either one, go to **Settings → Event Settings**, edit **Brand name** or **Company name** and tap **Save settings**. Changes appear immediately in the preview. On upgrade, each previous default changes independently. Other custom values are kept.

## Version 1.4 (previous behavior)

Open **Settings → Event Settings**, edit **Brand name** and **Company name**, then tap **Save settings**. The two values are independent. The initial names are ORBIT CARNIVAL and STARLIGHT RIDES. When upgrading, each unchanged v1.3 default is replaced with its new value. Customized names are retained.

The project brand now heads the receipt. The evaluation marker is part of the CUSTOMER RECEIPT line. Project QR codes remain separate from live admission tickets.

## Version 1.3 (previous behavior)

[View the project ticket](docs/names.png). All six Android 17 instrumentation tests passed.

Open **Settings → Event Settings**, change **Brand name** and **Company name** separately, then tap **Save settings**. The project receipt uses the brand for the heading and prints the company on its own line. Both fields accept up to 44 characters. There is no automatic prefix or suffix.

The project defaults are GALLE FACE CHRISTMAS CARNIVAL and DC CARNIVAL RIDES. Upgrades keep custom settings. If you previously entered a custom brand or company, edit it once to use the defaults. The project preview, PNG, PDF and USB project output use the same PROJECT DEMO identification. Live event and company fields remain separate.

## Version 1.2 (previous behavior)

All six Android 17 instrumentation tests passed. [View the ORBIT receipt](docs/orbit.png).

To replace MIDWAY on a project ticket, open **Settings → Event Settings → Project brand**, enter a name of up to 24 characters and tap **Save settings**. The preview updates while typing. With the default event and company, setting the brand to ORBIT produces ORBIT CHRISTMAS CARNIVAL and ORBIT RIDES. A custom company is shown after the brand unless it already begins with that name.

This applies to new short project tickets, including PNG, PDF and USB project printing. Historical reprints keep their original settings. Live receipts continue to use the Event name and Company fields directly. Existing profiles without a brand start with MIDWAY.

## Version 1.1

Installed over v1.0 on Android 17. All five instrumentation tests passed. Physical USB output still needs printer verification.

<img src="docs/project.png" width="320" alt="Project receipt rendered on Android 17">

The default project receipt uses Midway branding and an independent QR. It contains the event, year, date range, company, ride, CUSTOMER RECEIPT and QR followed by the thermal effect. PNG, PDF and USB project printing use the same layout. The project QR remains outside the live admission namespace and does not create a sale. Duplicates retain their duplicate label.

Existing installation data stays on the device. The old default venue and operator display as MIDWAY CHRISTMAS CARNIVAL and MIDWAY RIDES in the short project layout. Other event names are retained and the company line includes Midway branding.

## Try the counter without a printer

1. Launch Midway. Replace TEMPEST, enter the price and optionally choose a local gallery image. The bundled carnival artwork is AI-generated. Gallery access uses a persistent document URI. Keep that file available on the phone.
2. Edit event and counter details and paper size. The default is 8 × 11 cm at 203 dpi. Check the small sample at the top, then save.
3. Tap the ride or **PRINT TICKET**. The orange Project Mode indicator means no printer permission or Android print dialog will appear. A disconnected USB profile also offers a sample.
4. **Replay feed** feeds the same paper again. **Regenerate** issues a fresh demonstration reference for the active ride. Use +/− to zoom, scroll the paper and save PNG or PDF through the file picker. PDF page dimensions are rounded to whole points. Print exported PDFs at actual size.
5. **Edit Ticket** opens active settings. Save to generate a new sample. In **Thermal Effect Simulation**, choose normal, failure (default, based on the last reference), or blank. Start is measured in cm after the QR quiet zone. Direction reverses the density inside the chosen band. The short project receipt begins with the event name. Only the simulation appears below the QR, even when a start offset is used. Normal project receipts have a PROJECT RECEIPT heading. Live output ignores all simulation options.

Use **Settings** to change saved values. Red numeric entries keep the last valid number. Save before leaving a form. Manage games to add, edit, disable, select or delete rides. The first available ride is used if the selected one is unavailable. The lock prevents casual taps, and logout closes the local activity. Neither is an authentication system.

## Build and install

Use JDK 21, Android SDK Platform 36 and Build Tools 35.0.0. Open this directory in Android Studio or set JAVA_HOME and ANDROID_HOME. The first Gradle sync downloads build dependencies. On Windows PowerShell run

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat connectedDebugAndroidTest
```

On macOS/Linux use `./gradlew`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Transfer it to your Android device and open the file to install, or use adb with a developer-enabled phone. Keep the signing key for upgrades. Uninstalling or clearing app storage removes settings and the ticket ledger. The APK is a debug build for testing.

Instrumentation tests use an in-memory ledger, render 18 paper combinations, check the changed ride name, decode a demo QR, compare the fade boundary with normal paper, verify live protection and exercise both export formats and raster framing. No physical USB device is required for these tests.

## USB OTG commissioning

- Check the printer manual for Android USB host compatibility, ESC/POS **GS v 0** raster support, roll width, head resolution and printable dots. Serial bridges, proprietary drivers and Bluetooth are outside this integration.
- Choose **Settings → Printer Settings → USB OTG Printer Mode**. Connect a powered printer via OTG. Scan if necessary, explicitly select a compatible printer or vendor-specific bulk interface and grant Android access. No job is sent automatically. A green indicator means an attached, authorized USB interface. It cannot verify ink, paper, protocol or physical completion.
- Presets assume 384 dots for 58 mm and 576 for 80 mm at 203 dpi. Adjust these to match the manual, then match the ticket width and DPI. At 58 mm use at least 0.5 cm on each side for 384 dots. The head is assumed centered. Physical dimensions use round(cm / 2.54 × DPI). Short paper scales content down. Resolve any QR or small type warnings before selling.
- **Print project ticket via USB** sends the selected project layout using a demonstration QR. Check orientation, margins, QR scanning, feed distance, contrast and handshake on real hardware. Darkness changes raster coverage. Feed uses ESC J, whose unit depends on firmware. Paper length excludes additional feed. There is no automatic cut.
- After saving USB mode, tapping a ride with an authorized printer issues a live ticket. Opening is retried up to three times. A partial send is never retried automatically. Test cable removal, reconnection, permission denial, paper-out and recovery on the actual model before use.

## History and accounting

Ticket numbers include the local Room sequence. Each ticket has a UUID QR payload and a short display reference. Samples have a separate DEMO prefix. No identifiers from reference photos are embedded. This is a local ledger without cross-device validation or synchronization.

Sent and cashier-confirmed live tickets count once. Pending and failed jobs need review. Check the paper, then confirm the last ticket, reprint as a marked duplicate from history or void with confirmation. A reprint uses the original event, ride, amount, time and QR. Voids retain their IDs. Samples never increase sales. Search affects the list. Totals use the entered dd/MM/yyyy date or today when empty.


## Version 1.0 emulator verification

Built and installed the debug APK on Android 17 x86_64. Version 1.0 passed four instrumentation tests. The manual check saved first-run settings, opened a sample, replayed the feed and changed TEMPEST to SKYSPIN on 5.8 × 10 cm paper. A force-stop and relaunch preserved the new ride and dimensions. No physical printer was used.

<img src="docs/counter.png" width="30%" alt="Cashier"> <img src="docs/preview.png" width="30%" alt="Default sample"> <img src="docs/custom.png" width="30%" alt="Renamed ride on narrow paper">
