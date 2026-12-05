package frc.robot.Subsystems.Intake;

import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.demacia.utils.motors.MotorInterface;
import frc.demacia.utils.motors.SparkMaxMotor;
import frc.demacia.utils.motors.TalonFXMotor;
import com.ctre.phoenix6.controls.Follower;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.MotorAlignmentValue;

import edu.wpi.first.util.sendable.SendableBuilder;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.DutyCycleEncoder;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;

public class IntakeSubsystem extends SubsystemBase {

  private final MotorInterface openingMotor;
  private final MotorInterface leftMotor;
  private final MotorInterface rightMotor;

  private final DutyCycleEncoder encoder;

  private int calibrateCycles = 0;

  private boolean isOpeningMotorCalibrated = false ;

  public IntakeSubsystem() {
    openingMotor = new TalonFXMotor(IntakeConstants.openingMotorConfig);
    leftMotor = new TalonFXMotor(IntakeConstants.leftIntakeMotorConfig);
    rightMotor = new TalonFXMotor(IntakeConstants.rightIntakeMotorConfig);
    ((TalonFX) rightMotor).setControl(new Follower(IntakeConstants.leftIntakeMotorConfig.id, MotorAlignmentValue.Opposed));

    this.encoder = new DutyCycleEncoder(IntakeConstants.encoderChannel);
    SmartDashboard.putData("Intake", this);
  }

  public void setOpeningMotorPower(double power) {
    openingMotor.setDuty(power);
  }
  

  public void setOpeningMotorPosition(double position) {
    openingMotor.setPositionVoltage(position);
  }

  public double getOpeningMotorPosition() {
    return openingMotor.getCurrentPosition();
  }

  public void setOpeningMotorEncoderPosition(double position) {
    openingMotor.setEncoderPosition(position);
  }

  public void calibrateOpeningMotorFromEncoder() {
    if (!isOpeningMotorCalibrated) {
     double angle = getEncoderAbsoluteAngle();
      openingMotor.setEncoderPosition(Math.toRadians(angle - IntakeConstants.openingMotorOffsetAngle));
      openingMotor.refresh();
      SmartDashboard.putString("Intake Debug", "calibrate - angle=" + angle + 
          ", offset=" + IntakeConstants.openingMotorOffsetAngle + 
          ", setTo " + Math.toRadians(angle - IntakeConstants.openingMotorOffsetAngle) + 
          ", encoderPosition=" + openingMotor.getCurrentPosition());
      isOpeningMotorCalibrated = true;
    }
  }

  public void setLeftMotorPower(double power) {
    leftMotor.setDuty(power);
  }

  public double getEncoderAbsoluteAngle() {
    double angle = -encoder.get();
    if (angle > -0.4) {
      angle -= 1.0;
    }
    return (angle*360.0)/(54.0/22.0);
  }
  @Override
  public void initSendable(SendableBuilder builder) {
    builder.setSmartDashboardType("Intake");
    builder.addDoubleProperty("Opening Motor Position", () -> Math.toDegrees(getOpeningMotorPosition()), null);
    builder.addDoubleProperty("Encoder Absolute Angle", () -> getEncoderAbsoluteAngle(), null);
    builder.addBooleanProperty("Calibrated", () -> isOpeningMotorCalibrated, null);
    builder.addBooleanProperty("Encoder Connected", () -> encoder.isConnected(), null);
  }

  @Override
  public void periodic() {
    openingMotor.refresh();
    rightMotor.refresh();
    leftMotor.refresh();
    // wait ~2 s for the absolute encoder, then retry until it is connected (was: one try at cycle 100,
    // even with the encoder unplugged -> wrong zero until reboot)
    if (calibrateCycles < 100) {
      calibrateCycles++;
    } else if (!isOpeningMotorCalibrated && encoder.isConnected() && DriverStation.isDisabled()) {
      // only while disabled: a zero that jumps while enabled would yank the intake into a hard stop
      calibrateOpeningMotorFromEncoder();
    }
  }
  
}
