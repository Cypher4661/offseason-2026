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
    public static final double gearRatio = (130.0/16.0) *5.0 *(32/18)*1.45;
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

    static {

      distanceToAngleDeg.put(1.45, 73.0);
      distanceToAngleDeg.put(2.0, 68.0);
      distanceToAngleDeg.put(2.5, 65.0);
      distanceToAngleDeg.put(3.0, 66.0);
      distanceToAngleDeg.put(3.5, 63.0);
      distanceToAngleDeg.put(4.0, 62.0);
      distanceToAngleDeg.put(4.5, 59.0);
      distanceToAngleDeg.put(5.0, 58.0);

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
