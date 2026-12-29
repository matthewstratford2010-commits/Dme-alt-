DME Aviation V5.23 - phone and Galaxy Watch Ultra
New: silent gyro operation (all audio removed), selectable 60/120-second gyro rundown. Also includes nearest VOR, VOR ident/name search, Home UK, CZ Home, active GPS fixes
and a reversible archive. Includes the V5.9 DME display and ADI needle test.

INSTALL (on the same Windows PC as previous builds):
1. Extract the entire ZIP into Downloads. Review Build-V523.ps1 and then
   open PowerShell. The following finds and unblocks only that script:
   $s = Get-ChildItem "$env:USERPROFILE\Downloads" -Filter "Build-V523.ps1" -File -Recurse | Select-Object -First 1
   if ($s) { Unblock-File -LiteralPath $s.FullName; Set-Location $s.DirectoryName; & .\START-V523.cmd }
2. Watch: choice 1 for side-by-side V5; phone: choose the same package
   variant you installed previously (1 original / 2 side-by-side).
   Keep the same PC and signing key. Do not uninstall the existing app.
3. Build reuses installed JDK/Gradle/Android SDK. APK folder opens on success.
   If a build fails, copy the full error. The precise V5.9 error was not supplied.
4. Existing earlier device settings are retained if installed as an update.

USE:
Swipe left from the ADI to the DME-style display. Tap SELECT TARGET.
- Nearest VOR: choose from up to 10 nearest reference stations, sorted by
  GPS horizontal distance. A fresh GPS fix (+/- 50 m or better) is required.
  VOR search also accepts ident/name. VOR, VOR-DME, VORTAC are included.
- Home UK: Bracknell RG42 2FE postcode centre (approximate, not house-level).
  CZ home: Kolonie 417, Hradec nad Moravici, published address point.
  Refine each from your present GPS position only when physically there.
- Mark GPS fix: capture a position at the moment you tap the option,
  give it a name, and save it. It becomes a DME target immediately.
- Active GPS fixes: select a stored point.
- Clear active fixes: move all active fixes to archive, not delete.
- Archived GPS fixes: use one for DME or restore it to the active list.
  Saved points are private local storage on each device; not synced to
  the other device or backed up by this app. Uninstall/clear app data
  can remove them. Do not share the APK/source if you want to keep
  the preset home locations private.
- NDB and selected-runway targets remain available.

REFERENCE DATA:
Builder uses cached nav-runways.tsv, nav-ndb.tsv, nav-vor.tsv if present.
Otherwise it attempts https://ourairports.com/data/ public CSV downloads.
The VOR TSV has id, ident, name, country, latitude, longitude, type,
frequency_khz. The platform is offline once the data has been included in APK.
If a database download fails, its lookup is unavailable, but other features
still build. Location lists are reference data, not live station status.
Home UK reference: https://www.doogal.co.uk/ShowMap?postcode=RG42+2FE
CZ home reference: https://www.mesec.cz/rejstrik-firem/adresni-misto-hradec-nad-moravici-417-74741-4336232

GPS horizontal distance only, not radio DME or ILS reception.
For recreational aviation observation, never operational navigation.
Readout blanks if GPS is stale/inaccurate or distance exceeds 999.9 NM.
No test of actual Android compilation, device installation, or Windows
database download was performed here; JVM and Java syntax checks passed.

ADI GYRO POWER:
- The CAGE reference mounting orientation is remembered across app restarts.
- Tap lower-left PWR ON/OFF. OFF marks attitude invalid immediately and retains
  the last display for the first quarter of the selected rundown, then simulates
  drift and toppling until the selected 60 or 120 seconds has elapsed.
  Choose the duration in the ADI menu. Default is 120 seconds; the choice is
  saved and applies to the next OFF cycle. ON repeats the simulated spin-up and needle test.
- Gyro operation is silent: all audio code and assets have been removed.
- Power state is remembered; after reopening while
  powered off, the ball is shown in its settled toppled state.

V5.23: fluorescent yellow-green LOC/G/S pointers in day mode, dimmer in night
mode. Startup/CAGE needle test uses the same colour. Demo signal-loss flicker
(default ON, selectable in ADI menu) briefly sweeps each needle independently
toward its stop and returns it while its red invalid flag is displayed.
Live GPS runway observation does NOT get artificial flicker: invalid/stale GPS
continues to show red flags. This is a visual simulation, never live radio ILS.

V5.23: long yellow instrument-frame localizer-style needle across ball, moving
orange lower runway marker synchronized to lateral deviation, brighter fixed
aircraft wings, additional lower-left ATT flag during invalid attitude, and
illuminated DH simulation. DH lights during startup/CAGE self-test and during
a timed demo interval; manual Test DH lamp in the ADI menu lights for 3 seconds.
The DH lamp is NOT triggered by real altitude or GPS and is never operational.
Live GPS runway observation retains the GPS OBS / NOT ILS label, no simulated
flicks or DH approach cue; invalid observations remove the relevant pointer.

V5.23: gyro now takes 30 seconds to spin up. First six seconds are the needle
self-test, then the horizon gradually settles; the two mechanical attitude
flags retract in sequence over the final 2.5 seconds if fresh tilt is available.
On power OFF the mechanical flags slide into place with a short stagger
(about 0.2–2 seconds), while invalid/power-off status and guidance suppression
are immediate. Startup and rundown continue while swiping instrument pages;
the mounting and tilt sensor remain active while the app is in foreground.
Pause releases sensors to avoid background usage; returning to the same activity
resumes the timer with fresh tilt data. A full app restart starts a new spin-up
if powered ON and retains the CAGE calibration. Gyro remains silent.

V5.23 also adds a long fluorescent horizontal glideslope needle across the ball,
synchronized exactly with the existing side pointer. Vertical localizer-style
needle and horizontal glideslope-style needle are independent, including during
demo flicks and needle self-test. Unknown GPS vertical data hides the horizontal
needle, while invalid lateral data separately hides the vertical needle.

V5.23 slip/skid ball: the curved tube above the lower localizer window uses
raw accelerometer apparent gravity, projected into the saved CAGE reference.
The ball rolls smoothly left/right, with two fixed neutral marks. Its live
movement is independent of gyro power, as a passive inclinometer would be.
Demonstration mode instead simulates movement. Missing, stale, near-freefall
or inverted apparent-gravity samples show SLIP -- rather than false centring.
The 15-degree full-scale travel and damping are visual design choices, not
calibration to a certified aircraft instrument. Mount the device securely
for meaningful observation. This is not a turn-rate indicator or flight aid.
An extra accelerometer listener runs while the app is in foreground, even
with the simulated gyro off, and is released on pause.

V5.23 FLIGHT MANAGEMENT COMPUTER (FMC / CDU-inspired, recreational):
- Swipe left from DME to the eighth instrument. On the phone in portrait mode,
  there is a working alphanumeric keypad and route scratchpad; LOAD opens the
  text importer for review. On the watch, ROUTE opens compact text dialogs.
- ROUTE: set departure and destination ICAO, add/search named reference points,
  enter decimal coordinates, select saved GPS fixes/home positions, or paste
  ordered waypoint rows (NAME,LAT,LON,AIRWAY). Imported point catalogue is
  saved locally (up to 500 points); up to 50 via points per active plan.
- Route-string import accepts ICAO/RWY endpoints, explicit named fixes,
  DCT and airway identifiers, and conventional SID/STAR labels at the ends.
  Unresolved/ambiguous points reject the import without replacing the route.
  The parser does NOT expand airway intermediate fixes, SIDs or STARs,
  validate AIRAC connectivity/availability, compute flight procedures or
  produce flight guidance. Imported airway labels describe the incoming leg.
- Built-in routes: LKMT-EGSS (historical abbreviated), LKPR-EGSS (historical),
  EGSS-LKMT (your supplied route string). The latter includes
  the explicitly named fixes and retains departure 22 / CLN2E and arrival
  UPLAV2W / 04 as text. It does NOT expand their procedures. These are sample
  GPS observation routes, not verified or current operational routes.
- LEGS shows named points and airway labels; tap an entry to select or remove.
  EXEC links the first via point (or destination) as the current DME target.
  NEXT moves to the following point. Optional GPS auto next in ROUTE menu,
  off by default, advances after two distinct fresh fixes within 0.6 NM.
  All live readings use phone/watch GPS and blank without fresh accurate GPS.
  DME can still select any of the earlier independent reference modes.
- ARRIVAL/WX: explicitly select destination runway for the ADI GPS runway
  observer; choose departure/destination METAR station for weather/auto QNH
  after confirmation. No enroute fake ILS, autopilot or flight controls.
  Route activation does not change the runway or QNH automatically.
- Routes and imported reference points persist on each device; not synced.
  Editing a route deactivates it until EXEC or SELECT LEG. Loading a preset
  replaces the current route only after confirmation; saved GPS fixes remain.
- Windows builder caches Europe/UK airports from OurAirports. Presets and
  manual coordinates work without this file; additional airport/VOR/NDB
  lookups depend on successful database builds. For other enroute fixes,
  optionally supply your authorized nav-fixes.tsv alongside START-V523.cmd:
  one line per fix: IDENT<TAB>LATITUDE<TAB>LONGITUDE (decimal degrees).
  No live AIRAC subscription or all-Europe airway graph is included.
- Reference sources for demonstration points: Flight Plan Database plan
  https://flightplandatabase.com/plan/143996 (Prague), historical abbreviated
  Ostrava itinerary https://flightplandatabase.com/u/icetigerCZ/plans?page=6,
  Czech AIP LKMT ARP and ENR 3.2, OpenNav Czech and German point listings,
  Flight Plan Database plans 6454622, 9079521, 8116967, and OurAirports CLN
  reference. These data are not checked for current navigation validity.
- For recreational observation only. The instruments are not suitable for
  actual aircraft navigation, guidance, approach or landing decisions.

V5.23 DME satellite status:
- Above the DME readout, GPS LOCK shows a recent GPS position with estimated
  horizontal accuracy of 50 metres or better (same freshness and accuracy
  limits as the GPS distance calculation). SEARCHING / STALE / LOW ACC /
  GPS OFF / PERMISSION show why the position is not usable. No old position
  should be mistaken for a usable DME measurement.
- SAT used/reported is from Android's GNSS status callback. Mean C/N0 (dB-Hz)
  uses satellites reported as used in the last fix, or all reporting valid
  levels when none are used (marked VIEW). Four bars are display-only bins
  (<20, 20–29, 30–39, >=40 dB-Hz), not a navigation integrity indication.
- Some devices do not expose GNSS satellite callbacks. In that case the
  actual GPS position may still be usable and lock shown, while satellite
  counts and strength are blank. Satellite status older than 5 seconds
  also blanks. Tap DME > GPS satellite status for details.
- GNSS callback is registered only during foreground GPS use and released
  on pause. Applies to every DME target, including active FMC waypoint.
- All existing route and instrument links remain unchanged.

V5.23 DME distance units:
- Tap the amber numeric DME window to cycle NM -> MI -> KM -> NM.
  Hold the window or select Distance unit in the DME menu to choose directly.
- NM is nautical miles; MI is ordinary (statute) miles; KM is kilometres.
  The selected unit is clearly labelled and retained on each device.
- The display can show up to 9,999.9 in the selected unit, automatically
  expanding to four integer digits for longer distances. Invalid or stale GPS
  still blanks the readout, and off-scale readings remain blank.
- The same choice applies to every DME target, including the active FMC leg,
  without changing any route calculations or waypoint sequencing. FMC and
  runway observation distances retain their aviation-standard NM labels.
- Tap the small 0.0 / 0.00 button inside the lower-left of the numeric DME
  window (or Decimal places in the menu) to toggle 1 or 2 decimal places,
  saved independently of unit. Stale GPS blanks every digit in either mode.
  Long-distance values fit up to 9999.9 or 9999.99 respectively.
  The extra displayed digit does NOT improve GPS accuracy.
- Optional installation helper: after successfully building, run
  powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\Install-V523.ps1 -ApkFolder "path to the new V5.23 APK folder"
  It prompts for the exact watch/phone ADB serial or debugging address.
  Enter skips each device. Wireless pairing/USB authorization must already
  be completed. It uses install -r only; never uninstalls an existing app.

V5.23 GPS trip recorder, return and HSI (phone-first):
- Swipe after the FMC page for the trip plotter, then HSI. Tap REC, name the
  trip and grant precise location and notification permission if requested.
  A visible foreground location service records the first valid GPS fix and
  subsequent valid positions at least five minutes apart. STOP saves a final
  fresh position if it differs from the last recorded point. No invented fixes.
- The recording is designed to continue while switching instruments or with
  the screen locked; Android battery management, GPS loss, force-stop or reboot
  can interrupt recording. Test screen-off behaviour on your Samsung phone.
  There is no automatic restart. Previously saved points remain. The service
  notification has a STOP action. Each trip is capped at 3,000 recorded points.
- TRIPS opens the local archive. RETURN reverses the selected trip's saved
  coordinates. After two distinct fresh fixes within 0.5 statute miles,
  including the reported GPS accuracy, the next recorded point becomes active.
  The DME shows next-point distance and estimated HH:MM to that point using
  current GPS ground speed. Tap the plot for estimated total remaining time.
  Tap the plot for return options: show DME, manually skip, cancel without
  deleting the saved trip. Automatic sequencing requires the app foreground
  and return DME mode selected. Phone/watch databases are separate.
- HSI uses a classic-style rotating compass card referenced to GPS TRUE
  TRACK, not aircraft heading. Yellow course arrow and lateral bar represent
  geometric comparison against the active FMC segment or reverse breadcrumb
  segment. Tap HSI to choose FMC or return; the ADI cross-needles use the same
  source when runway observation is not enabled. The distance windows show
  next fix and total along the remaining straight-line points, not two radios.
  They retain the DME unit and precision settings.
- Full-scale lateral deviation is 0.5 NM. If the device provides accurate GPS
  mean-sea-level altitude, each new breadcrumb saves it. For return segments
  with altitude at both ends, the vertical needle compares live MSL altitude
  to a linear interpolated recorded altitude profile (full-scale 150 m).
  No altitude data or ordinary FMC leg: VERT flag, no fabricated glide slope.
  The first return point has no previous recorded leg; the bar flags until
  one is established. Stale GPS and positions beyond the active finite leg
  also flag. The HSI card flags stationary/invalid GPS ground track.
- These are recreational GPS comparisons, not radio ILS, airworthiness-
  certified flight instruments, VNAV, terrain clearance or route guidance.
  Five-minute samples can miss bends and obstacles; straight connectors are
  not a safe retrace route. Do not rely on these displays for flight or
  driving decisions. The route database is not a current airway graph.
- Java calculation tests and Java syntax parsing passed; Android Gradle build,
  rendering, background behaviour, and installation have not been tested here.

V5.23 classic HSI and selectable course:
- New grey chamfered metal-style frame, twin recessed amber seven-segment
  windows, rotating black compass card, fixed white aircraft silhouette,
  split amber course arrow, lateral CDI, vertical shutter, TO/FROM triangle
  and indication, and a textured CRS rotary knob.
- Tap the HSI face to choose an executed FMC leg or active trip return.
  AUTO follows the geometry of the selected active leg as before.
- Drag around the CRS knob to rotate the manually selected true course.
  Tap the knob instead to enter a course from 000 to 359 degrees or choose
  AUTO. The selected true course is retained in device-local preferences.
- In MAN mode, the selected course defines a great-circle line through the
  active waypoint (within a 2,000 NM observation radius). The lateral bar
  represents cross-track offset; full-scale is 0.5 NM. TO/FROM is computed
  by whether the fix lies ahead or behind along the selected course, not
  by the device's direction of travel. At the perpendicular boundary or
  within the accuracy band near the fix it blanks rather than guessing.
  Reciprocal course selection reverses both TO/FROM and lateral sense.
- MAN pauses automatic FMC/return sequencing; selecting a new route or
  manually advancing a leg resets to AUTO. Restore AUTO to continue sequencing.
  MAN has no vertical profile: the vertical red flag stays visible.
- GPS ground track requires motion, so a stationary or stale fix flags TRK.
  No radio VOR, ILS receiver or certified navigation guidance is provided.
- Preview is from the actual Canvas drawing code with example GPS data on a
  Java desktop graphics adapter; real Android rendering may differ slightly.

V5.23 unified DME / HSI / ADI:
- The selected DME target is now the shared reference for distance and course
  displays, including HOME UK, CZ HOME, VOR/VOR-DME/VORTAC references, NDB,
  active or archived marked GPS fixes, a runway reference, FMC active leg
  and recorded return waypoint. No second entry is required. The HSI menu
  can open the same DME target chooser. The artificial horizon's lateral
  needle also uses the chosen reference, unless its needles are hidden or
  it is in its simulated demo/test mode.
- For a single fixed reference, AUTO establishes the true course through it
  using the first sufficiently accurate GPS fix after selecting it. The
  course is held, not repeatedly re-centred. The lateral CDI and TO/FROM
  flag indicate offset from that fixed great-circle alignment. Select AUTO
  again to establish a new direct course. Its geometry is limited to 2,000
  NM. No course is invented if the starting point is too close to the fix.
- MAN allows the CRS knob to rotate a selected true course through ANY of
  these references. Manual and direct courses are bound to reference ID
  and coordinates; changing/adjusting the reference resets the course.
  Older V5.21 manual course settings lack target identity, so they reset to
  AUTO on upgrade rather than attaching a stale bearing to the wrong fix.
- The HSI next-distance window matches the DME, with the same unit and
  decimals. Total distance remains available only for FMC or trip return.
  Stationary GPS gives a north-up compass card with the TRK flag, while
  available course and cross-track geometry can still be displayed.
- Runway selection explicitly activates shared runway observation, including
  GPS vertical geometry when usable. Other standalone points have no
  vertical profile: their VERT flag remains displayed. The FMC has no
  vertical profile unless available from recorded return points. MAN has
  no fabricated glide slope or vertical profile. Selecting a different DME
  reference disables previously selected runway observation. The FMC plan
  remains saved. Optional automatic route progression runs only while that
  route is the active DME reference, and pauses in MAN.
- Recreational GPS observations only, not radio navigation, flight guidance or
  a safe route planner. Source syntax and calculation tests passed, including
  UK-CZ long range and fixed/direct course tests. Android build and actual
  GPS, rendering, foreground service, and phone/watch operation not tested here.

V5.23 HSI course edit and needle correction:
- Corrected NaN canvas rotation when GPS ground track is unavailable. The
  HSI is north-up in this case, and the red TRK flag stays visible. With
  fresh GPS position the CDI and TO/FROM remain visible even while stationary.
  Invalid or stale position shows LAT instead of an invented deviation.
- Tap CRS knob or numeric CRS adjustment to unlock. The knob and dial rim
  highlight in red/orange. Drag a finger around the compass card to rotate
  the course; the central yellow deviation bar updates immediately. Tap
  CRS again to lock. Leaving the page or pausing the app locks the control.
  Long-press CRS while locked to enter a course numerically; select AUTO
  in that dialog or HSI options to restore automatic course.
- The GitHub Actions cloud-test workflow builds separate .cloudtest package
  IDs for phone and watch, leaving existing installations and their saved
  settings untouched. It uses an ephemeral developer debug signature in
  this first test; later updates require a persistent signing key configured
  privately. Never commit signing keys or passwords to a public repository.

V5.24 ADI mechanical cross pointers:
- New amber illuminated pointer blades with dark curved mounting stems,
  metallic shadow and highlights. Full-scale travel increased to 82 design
  units from 47/48. Both needles move independently in the bezel frame
  rather than following the rotating attitude ball, and draw over the wings.
- Preserves GPS observation versus simulated ILS labels, independent loss
  flags/flicker in demo, CAGE/start-up sweep, 30 second spin-up and power-down.
- Cloud-test package remains separate from the original application. A new
  ephemeral signature may require uninstalling only the previous cloud test.

V5.25 accelerating simulated gyro wobble:
- Smooth frequency ramp during the existing 30-second spin-up, from
  0.16 to 9 visible oscillations per second, with decreasing swing near
  operating speed. CAGE is extended to 3 seconds (0.65 to 8.5 Hz) to
  visibly demonstrate the acceleration. Both settle exactly to target.
- Visual simulation only; not a measurement of rotor speed or actual
  aircraft gyro dynamics. Existing flags, needle tests and live sensor
  calibration logic are preserved.

V5.30 HSI: tap TRUE/MAG to select GPS true track or device magnetic heading. Magnetic mode uses north-referenced rotation sensor, not aircraft heading. Variation from Android geomagnetic model at fresh GPS fix converts true bearing/course. Independent thin yellow GPS bearing pointer follows shared target, optional in HSI menu. Red HDG/LAT flags when unavailable; no invented bearings.

V5.31 Radar orientation: tap radar settings > Orientation. Default TRK UP uses GPS direction of travel above 3 kt with session-only last-track hold. HDG UP uses device compass converted to true with fresh GPS magnetic variation, or labelled north-up when unavailable. NORTH UP is fixed. All weather, terrain, course and traffic layers share the smoothed true bearing. Modes are saved; compass heading does not represent aircraft heading. Observation only.

V5.32 Phone: portrait full-height radar, 1/2/5/10/20/40/80/160/320 NM range (nautical miles), zoom +/−, pan up/down in 1/4 range steps and recenter, direct WXR/TERR and heading/TFC controls. Panning is viewport only; the true-bearing raster, ownship and reported contacts shift together. Buffer requests are capped at 640 NM; traffic at 250 NM and provider age limits. Weather resolution is unchanged by display zoom; tilt remains illustrative. Cached layers are drawn at their actual coverage scale while new data is requested. Watch retains compact layout.

V5.33 Phone: forward-only 160-degree sector (±80°), sweep and arcs, panning/zoom retained. North-up sector uses valid GPS track, compass or held track; no forward data without a reference. Smaller cached frames are not displayed as full coverage. Terrain viewport uses bounded parallel tile requests and adaptive tile zoom; unknown/partial data remains grey. Weather queries remain rate limited.

V5.34: ILS SIM selector (ICAO entry or nearest airfields; airport/runway data is not an ILS facility catalogue), persistent selected simulated approach, independent ADI cross needles, RMI GPS bearing page with VOR/ADF/selected approach references, green fresh applied METAR QNH lamp, amber pending/stale and dark manual/STD. No radio receiver, certified procedures, terrain clearance or real approach guidance. Nearest is measured to closest catalogued runway end, not the airport terminal. Swipe after radar to RMI, tap to open selector.

V5.35: dedicated 13th page, an original classic-style barometric VSI. Swipe past the RMI (or swipe backward from the altimeter), tap the dial to toggle ±2,000 or ±6,000 ft/min; hold for range and day/night menu. Range saved per device. Left zero, climb above and descent below; high range expanded near zero and compressed beyond 2,000. Signed digital reading rounded to 10 ft/min; needle clips at the chosen range with LIMIT indication, reading remains independent. Missing/stale sensor or barometric rate retracts needle and displays V/S INVALID. QNH changes, sensor gaps and app resume reset the rate estimator. This is a pressure-derived observation, not a certified instrument or accelerometer-assisted IVSI.
