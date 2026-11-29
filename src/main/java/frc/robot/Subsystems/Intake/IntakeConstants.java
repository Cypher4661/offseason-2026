package frc.robot.Subsystems.Intake;

import frc.demacia.utils.motors.TalonFXConfig;
import frc.demacia.utils.motors.SparkMaxConfig;
import frc.demacia.utils.motors.BaseMotorConfig.Canbus;

public class IntakeConstants {

  public static final TalonFXConfig openingMotorConfig = new TalonFXConfig(30, Canbus.CANIvore, "openingMotor")
        //.withRadiansMotor(54.0/22.0)
        .withRadiansMotor(54.0/21.0)
        .withBrake(true)
        .withInvert(false)
        .withPID(0.25, 0.0, 0.01, 0.0, 0.0, 0.0, 0.0)
        .withMaxPositionError(5)
        .withCurrent(40)
        .withVolts(5);
  public static final double openingMotorOffsetAngle = 53.369082667560406;

  public static final TalonFXConfig leftMotorConfig = new TalonFXConfig(31, Canbus.CANIvore, "leftMotor")
        .withBrake(false)
        .withInvert(false)
        .withPID(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        .withCurrent(40)
        .withVolts(12);

  public static final TalonFXConfig rightMotorConfig = new TalonFXConfig(32, Canbus.CANIvore, "rightMotor").withBrake(true).withInvert(false);


  public static final int encoderChannel = 9;

}
