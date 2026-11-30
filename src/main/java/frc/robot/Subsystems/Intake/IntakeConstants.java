package frc.robot.Subsystems.Intake;

import frc.demacia.utils.motors.TalonFXConfig;
import frc.demacia.utils.motors.SparkMaxConfig;
import frc.demacia.utils.motors.BaseMotorConfig.Canbus;

public class IntakeConstants {

  public static final TalonFXConfig openingMotorConfig = new TalonFXConfig(30, Canbus.CANIvore, "openingMotor")

        .withRadiansMotor((54.0/22.0)*15.0)
        .withBrake(true)
        .withInvert(true)
        .withPID(4, 0.0, 0.01, 0.05, 0.0, 0.0, 0.0)
        .withMaxPositionError(1)
        .withCurrent(40)
        .withVolts(12);
  public static final double openingMotorOffsetAngle = -199.90627566432354;

  public static final TalonFXConfig leftIntakeMotorConfig = new TalonFXConfig(31, Canbus.CANIvore, "leftMotor")
        .withBrake(false)
        .withInvert(false)
        .withPID(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        .withCurrent(40)
        .withVolts(12);

  public static final TalonFXConfig rightIntakeMotorConfig = new TalonFXConfig(32, Canbus.CANIvore, "rightMotor").withBrake(true).withInvert(false);


  public static final int encoderChannel = 9;

}
