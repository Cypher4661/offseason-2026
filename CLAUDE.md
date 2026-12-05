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
- Dashboard `CustomState`: `SHOOT_TEST` (manual velocity/angle from "Shooter Command"), `SHOOT_TOWER`, `EMERGENCY_STOP`.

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
- Currently the shooter uses `withMeterMotor(35.0/24.0, 0.104)`: this is suspected wrong (real ratio 25/35 speed-up). The "m/s" in the tables is therefore NOT real surface speed.
- `withRadiansMotor(gearRatio)` → radians of the mechanism.
- Watch for Java integer division in ratios (`32/18 == 1`).

## Shot-lookup website
- Team web tool (Claude artifact "Cypher 4661 Shot Lookup") computes motor RPM/RPS and hood angle per distance, learns grip/drag/hood-offset from logged test shots, and exports `InterpolatingDoubleTreeMap` Java (`MOTOR_RPS`, `HOOD_DEG`).
- Distance on the website = from the shooter exit to the hub centre.

## Known open issues (from the 2026-12-05 review)
1. `RobotDataCenter.setRobotPoseAndSpeeds` is never called → `hubDistance` is always 0.
2. Angle table holds 58–73° (launch angle) but the hood is clamped to 0–29° → never "ready" in `NONE` state.
3. Hood `gearRatio` uses `(32/18)` integer division.
4. `isRed` is set only from the dashboard, not from `DriverStation.getAlliance()`.
5. Shooter gear ratio direction (35/24) suspected wrong; `openIntake` auto command lacks `addRequirements` and never ends; no debounce on ready check; calibration runs once at cycle 100.
