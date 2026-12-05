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
    public static final double tolaranceVelocity = 1.0;
    public static final TalonFXConfig shooterMotorLeft1Config = new TalonFXConfig(20, Canbus.CANIvore, "shooterMotorLeft1")
        .withMeterMotor(35.0/24.0 , 0.104)
        .withBrake(false)
        .withInvert(false)
        .withPID(0.3, 0.0, 0.0, 0.12665, 0.57, 0.06403, 0.0)
        .withFeedForward(-0.004, 0.000)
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
        .withPID( 0, 1.2, 0.00, 0.05, 0, 0, 0, 0);
    public static final MotorInterface angleMotor = new SparkMaxMotor(angleMotorConfig);

  }

  public static final class kicker {
    public static final double KickerDuty = 0.5;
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

    public static final double minDistance = 0.5;
    public static final double maxDistance = 4.0;

    // HOOD degrees (0 = straight up, 29 = flattest), same convention as the shot-lookup website.
    // Converted from the old launch-angle table (58-73 deg from horizontal) with hood = 90 - launch
    // (website hood offset = 0), clamped to 0-29. The old values were never reached on the robot
    // (the hood was always clamped to 29), so these are untested starting points: tune them.
    static {

      distanceToAngleDeg.put(1.45, 17.0); // was 73
      distanceToAngleDeg.put(2.0, 22.0);  // was 68
      distanceToAngleDeg.put(2.5, 25.0);  // was 65
      distanceToAngleDeg.put(3.0, 24.0);  // was 66
      distanceToAngleDeg.put(3.5, 27.0);  // was 63
      distanceToAngleDeg.put(4.0, 28.0);  // was 62
      distanceToAngleDeg.put(4.5, 29.0);  // was 59 (31, clamped)
      distanceToAngleDeg.put(5.0, 29.0);  // was 58 (32, clamped)

    }
  }

  public static final class velocityLookup {
    public static final InterpolatingDoubleTreeMap distanceToVelocity = new InterpolatingDoubleTreeMap();

    static {
      distanceToVelocity.put(1.45, 13.2);
      distanceToVelocity.put(2.0, 13.8);
      distanceToVelocity.put(2.5, 14.5);
      distanceToVelocity.put(3.0, 15.0);
      distanceToVelocity.put(3.5, 16.0);
      distanceToVelocity.put(4.0, 17.0);
      distanceToVelocity.put(4.5, 17.5);
      distanceToVelocity.put(5.0, 18.3);
    }
  }

}
