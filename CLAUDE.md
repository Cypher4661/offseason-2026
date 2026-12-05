# Cypher 4661 – offseason-2026-3

FRC robot code for the 2026 game REBUILT (WPILib Java, command-based, Phoenix 6, PathPlanner, REVLib, Limelight).
Team code is in `src/main/java/frc/robot`; the team library is `src/main/java/frc/demacia` (motors, log, chassis, vision utils).

## Rules for every agent and session
- **No code change without the user's explicit approval.** Propose a diff first; edit only after a clear yes.
- Work on a branch, never directly on `main`/`dev`. One logical change per commit.
- Answer the user in Hebrew; keep identifiers, code and commit messages in English.
- Never commit the stray `index.html` in the repo root (it is a copy of the shot-lookup website, not robot code).
- Build check: `./gradlew build` (Windows: `gradlew.bat build`). Do not deploy to the robot; the team deploys.

## How the robot runs
- `RobotDataCenter` holds shared state as static fields (`hubDistance`, `iWantToShoot`, `isReadyToShoot`, `isShootingHeadingOK`, `area`, `shift`, `isRed`, `castomState`).
- Every subsystem has one default command that reads that state:
  - `ChassisDrive` (driver controller 0; triggers rotate; while shooting, the back of the robot auto-aims at the hub)
  - `ShooterCommand` (distance → lookup tables → flywheel velocity + hood angle → `isReadyToShoot`)
  - `indexerKickerCommand` (feeds only when `iWantToShoot && isReadyToShoot && isShootingHeadingOK`)
  - `intakeCommand`
- Buttons: RB = shoot mode toggle, LB = intake open toggle, A = intake spin toggle, Back = zero heading.
- Dashboard `CustomState`: `SHOOT_TEST` (minimal shot test, see `ShotTester`), `SHOOT_TOWER`, `EMERGENCY_STOP`.

## Hardware map (CAN, CANivore unless noted)
| Mechanism | IDs | Notes |
|---|---|---|
| Shooter flywheel | 20 leader, 21/23/24 followers | 4 × Kraken X60. Motor→main roller 35:25 speed-up. Main roller 4 in, hood rollers 32 mm, main→hood 20:59 timing belt (hood surface moves against the ball) |
| Hood | SparkMax 26, abs encoder DIO 8 | 0° = straight up, 29° = flattest. Launch angle from horizontal = 90 − hood − offset |
| Kicker | 22 leader, 25 follower | |
| Indexer | 41 leader, 42 follower | |
| Intake | 30 opening (abs encoder DIO 9), 31/32 rollers | |
| Swerve | Rio CAN bus, Pigeon | |

## Units – read before touching the shooter
- `TalonFXConfig.withMeterMotor(gearRatio, diameter)` sets `SensorToMechanismRatio = gearRatio / (π·diameter)`, where `gearRatio` = **input/output** (motor turns per mechanism turn). Velocity is then in m/s of that surface.
- **Shooter flywheel is in MOTOR rot/s** (no `withMeterMotor`), the unit the website exports. Gains were converted from the old `withMeterMotor(35/24, 0.104)` tuning with factor 4.4635. Lookup tables in `ShooterConstants` come from the website; paste new website exports there.
- Lookup distance = shooter exit → hub centre = `hubDistance − EXIT_BEHIND_CENTER_M` (measure that constant).
- Hood tables are in hood degrees (0–29). Hood `gearRatio` = 58.91 (tuned; `32/18` was integer division) – verify with a protractor.
- `withRadiansMotor(gearRatio)` → radians of the mechanism.
- Watch for Java integer division in ratios (`32/18 == 1`).

## Shot-lookup website
- Team web tool (Claude artifact "Cypher 4661 Shot Lookup") computes motor RPM/RPS and hood angle per distance, learns grip/drag/hood-offset from logged test shots, and exports `InterpolatingDoubleTreeMap` Java (`MOTOR_RPS`, `HOOD_DEG`).
- Distance on the website = from the shooter exit to the hub centre.

## Status (branch fix/shooter-critical, 2026-12-05)
The review issues are fixed in code (pose → hubDistance, alliance from DS, hub shifts per 2026 game data, hood table/clamp, calibration retry + manual zero, chassis speeds, auto named commands, debounce, followers). Nothing has been verified on the robot yet.
Still to measure on the robot: `EXIT_BEHIND_CENTER_M`, hood gear ratio, hood kP, the website model (log test shots on the website, re-export the tables).
Auto: `Shoot` / `StopShoot` / `OpenIntake` / `CloseIntake` named commands exist; the chassis does not turn to the hub in auto, so a path must end facing it.
Dashboard: `CustomState = SHOOT_TEST` uses `Shot Test/Distance (m)` (website tables) + D-pad trim (up/down rps, right/left hood), optional `Shot Test/Hood Override (deg)` (-1 = off); X/B/Y/Start log rows to /home/lvuser/shot_log.csv. `Shooter Command/Target *` values are read-only. Alliance: `Alliance` chooser AUTO/RED/BLUE (FMS always wins; auto paths still flip by the Driver Station).
Elastic layout file: C:\Users\trp46\Documents\elastic_layout_shot_test.json (widget x/y/width/height must be decimals like 384.0).
