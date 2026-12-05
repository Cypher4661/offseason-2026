package frc.robot.Subsystems.Shooter;

import frc.demacia.utils.motors.TalonFXConfig;
import frc.demacia.utils.motors.TalonFXMotor;
import frc.demacia.utils.motors.SparkMaxConfig;
import frc.demacia.utils.motors.SparkMaxMotor;
import edu.wpi.first.math.interpolation.InterpolatingDoubleTreeMap;
import frc.demacia.utils.motors.BaseMotorConfig.Canbus;
import frc.demacia.utils.motors.MotorInterface;

public class ShooterConstants {

  public static final class Shooter {
    // UNITS: flywheel velocity is MOTOR rotations per second (rps), the same unit the shot-lookup
    // website exports (MOTOR_RPS). No withMeterMotor -> SensorToMechanismRatio = 1.
    // The old config was withMeterMotor(35/24, 0.104) = 4.4635 motor-rps per "m/s"; every gain below
    // is the old tuned gain converted exactly (kP, kV, kA divided by 4.4635, kV2 by 4.4635^2, kS unchanged),
    // so the motor behaves the same for the same physical speed.
    public static final double OLD_MPS_TO_MOTOR_RPS = (35.0 / 24.0) / (Math.PI * 0.104); // 4.4635
    public static final double tolaranceVelocity = 4.5; // motor rps (was 1.0 "m/s" = 4.46 rps)
    /** Seconds the flywheel must stay inside the tolerance before it counts as ready. */
    public static final double READY_DEBOUNCE_SEC = 0.1;
    /** Distance (m) from robot centre back to the shooter exit, along the robot's back. MEASURE IT.
     *  The website's distance is shooter exit -> hub centre; hubDistance is robot centre -> hub centre. */
    public static final double EXIT_BEHIND_CENTER_M = 0.0;
    public static final double TOWER_RPS = 10.0 * OLD_MPS_TO_MOTOR_RPS; // same physical speed as the old 10 "m/s"
    public static final double TOWER_HOOD_DEG = 20.0;
    public static final TalonFXConfig shooterMotorLeft1Config = new TalonFXConfig(20, Canbus.CANIvore, "shooterMotorLeft1")
        .withBrake(false)
        .withInvert(false)
        .withPID(0.3 / OLD_MPS_TO_MOTOR_RPS, 0.0, 0.0, 0.12665, 0.57 / OLD_MPS_TO_MOTOR_RPS,
            0.06403 / OLD_MPS_TO_MOTOR_RPS, 0.0)
        .withFeedForward(-0.004 / (OLD_MPS_TO_MOTOR_RPS * OLD_MPS_TO_MOTOR_RPS), 0.000)
        .withMaxPositionError(5)
        .withCurrent(40)
        .withVolts(12);
    public static final MotorInterface shooterMotorLeft1 = new TalonFXMotor(shooterMotorLeft1Config);
    public static final TalonFXConfig shooterMotorRight1Config = new TalonFXConfig(23, Canbus.CANIvore,"shooterMotorRight1").withBrake(false).withInvert(false);
    public static final MotorInterface shooterMotorRight1 = new TalonFXMotor(shooterMotorRight1Config);
    public static final TalonFXConfig shooterMotorLeft2Config = new TalonFXConfig(21, Canbus.CANIvore, "shooterMotorLeft2").withBrake(false).withInvert(false);
    public static final MotorInterface shooterMotorLeft2 = new TalonFXMotor(shooterMotorLeft2Config);
    public static final TalonFXConfig shooterMotorRight2Config = new TalonFXConfig(24, Canbus.CANIvore, "shooterMotorRight2").withBrake(false).withInvert(false);
    public static final MotorInterface shooterMotorRight2 = new TalonFXMotor(shooterMotorRight2Config);
  }

  public static final class Angle {
    public static final double minimumDegree = 0.0;
    public static final double maximumDegree = 29.0;
    public static final double toleranceAngle = 2.0;
    public static final double offsetAngle = 8;
    // Same value as before (58.91). The old code had (32/18), which is integer division = 1, and the
    // 1.45 factor was tuned on the robot with that. So 32/18 is NOT applied here on purpose.
    // TODO measure: move the hood to 0 and 29 deg with a protractor and compare to "CurrentAngle".
    // If the real stage is 32:18 the nominal ratio would be 72.2 (8.125 * 5 * 1.778).
    public static final double gearRatio = (130.0/16.0) * 5.0 * 1.45;
    public static final SparkMaxConfig angleMotorConfig = new SparkMaxConfig(26, "Angle")
        
        .withRadiansMotor(gearRatio)
        .withBrake(true)
        .withInvert(false)
        .withCurrent(40)
        // kP was 1.2: a 2 deg error gave only ~0.5 V, so the hood stopped short and was pushed off its
        // angle by the balls. 5.0 = ~2 V at 2 deg. Starting value, tune live with "Hood Tuning/kP".
        .withPID( 0, 5.0, 0.00, 0.05, 0, 0, 0, 0);
    /**
     * Static-friction push (volts) added in the direction of the error while the hood is more than
     * HOOD_KS_DEADBAND_DEG away, so small corrections don't stall. Tune live with "Hood Tuning/kS".
     */
    public static final double HOOD_KS_VOLTS = 0.3;
    public static final double HOOD_KS_DEADBAND_DEG = 0.5;
    public static final MotorInterface angleMotor = new SparkMaxMotor(angleMotorConfig);

  }

  public static final class kicker {
    // negative = into the shooter (the direction the feed command has always used)
    public static final double KickerDuty = -0.5;
    public static final TalonFXConfig kickerMotorLeftConfig = new TalonFXConfig(22, Canbus.CANIvore,"kickerMotorLeft")
        .withBrake(false)
        .withInvert(false)
        .withCurrent(40)
        .withVolts(12);;
    public static final MotorInterface KickerMotorLeft = new TalonFXMotor(kickerMotorLeftConfig);

    public static final TalonFXConfig kickerMotorRightConfig = new TalonFXConfig(25, Canbus.CANIvore,"kickerMotorRight").withBrake(false).withInvert(false);
    public static final MotorInterface KickerMotorRight = new TalonFXMotor(kickerMotorRightConfig);

  }

  public static final class ShooterLookup {
    public static final InterpolatingDoubleTreeMap distanceToAngleDeg = new InterpolatingDoubleTreeMap();

    public static final double minDistance = 1.5;
    public static final double maxDistance = 6.0;

    // FROM THE SHOT-LOOKUP WEBSITE (Cypher 4661 Shot Lookup), 2026-12-05, mode "lowest speed that still
    // enters steeply", default model (no logged shots yet: grip 0.85, Cd 0.47, hood offset 0).
    // Key = distance shooter exit -> hub centre (m). Value = hood degrees (0 = straight up, 29 = flattest).
    // To update: log test shots on the website, then paste its HOOD_DEG export here.
    static {
      distanceToAngleDeg.put(1.50, 19.80);
      distanceToAngleDeg.put(1.75, 21.75);
      distanceToAngleDeg.put(2.00, 23.45);
      distanceToAngleDeg.put(2.25, 24.90);
      distanceToAngleDeg.put(2.50, 26.25);
      distanceToAngleDeg.put(2.75, 27.55);
      distanceToAngleDeg.put(3.00, 28.50);
      distanceToAngleDeg.put(3.25, 29.00);
      distanceToAngleDeg.put(6.00, 29.00);
    }
  }

  public static final class velocityLookup {
    public static final InterpolatingDoubleTreeMap distanceToVelocity = new InterpolatingDoubleTreeMap();

    // FROM THE SHOT-LOOKUP WEBSITE, same run as the hood table. Value = MOTOR rotations per second.
    // To update: paste the website's MOTOR_RPS export here.
    static {
      distanceToVelocity.put(1.50, 35.40);
      distanceToVelocity.put(1.75, 36.43);
      distanceToVelocity.put(2.00, 37.48);
      distanceToVelocity.put(2.25, 38.55);
      distanceToVelocity.put(2.50, 39.62);
      distanceToVelocity.put(2.75, 40.66);
      distanceToVelocity.put(3.00, 41.76);
      distanceToVelocity.put(3.25, 42.93);
      distanceToVelocity.put(3.50, 44.21);
      distanceToVelocity.put(3.75, 45.48);
      distanceToVelocity.put(4.00, 46.75);
      distanceToVelocity.put(4.25, 48.00);
      distanceToVelocity.put(4.50, 49.25);
      distanceToVelocity.put(4.75, 50.49);
      distanceToVelocity.put(5.00, 51.71);
      distanceToVelocity.put(5.25, 52.93);
      distanceToVelocity.put(5.50, 54.14);
      distanceToVelocity.put(5.75, 55.33);
      distanceToVelocity.put(6.00, 56.52);
    }
  }

}
