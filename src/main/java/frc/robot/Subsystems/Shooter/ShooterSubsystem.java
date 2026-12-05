package frc.robot.Subsystems.Shooter;

import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.util.sendable.SendableBuilder;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.DutyCycleEncoder;
import edu.wpi.first.wpilibj2.command.InstantCommand;
import edu.wpi.first.wpilibj.Encoder;
import edu.wpi.first.wpilibj.XboxController;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.demacia.utils.motors.MotorInterface;
import frc.robot.RobotContainer;
import frc.robot.RobotDataCenter;
import frc.robot.Subsystems.Intake.IntakeConstants;

import com.ctre.phoenix6.controls.Follower;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.MotorAlignmentValue;

public class ShooterSubsystem extends SubsystemBase {

  private final MotorInterface shooterMotorLeft1,shooterMotorRight1,shooterMotorLeft2,shooterMotorRight2,angleMotor;
  private final DutyCycleEncoder Encoder;
  public boolean isShooting = false, isCalibrated = false;
  private int calibrateCycles = 0;
  private int uncalibratedWarnCycles = 0;
  public double distanceFromHub, targetVelocity, targetAngle, x, y;


  public ShooterSubsystem() {
    super();

    this.angleMotor = ShooterConstants.Angle.angleMotor;
    this.shooterMotorLeft1 = ShooterConstants.Shooter.shooterMotorLeft1;
    this.shooterMotorRight1 = ShooterConstants.Shooter.shooterMotorRight1;
    this.shooterMotorLeft2 = ShooterConstants.Shooter.shooterMotorLeft2;
    this.shooterMotorRight2 = ShooterConstants.Shooter.shooterMotorRight2;
    applyFollowers();
    Encoder = new DutyCycleEncoder(8);
   

    SmartDashboard.putData("Shooter", this);
    // works while disabled too: rest the hood on its 0 deg stop, then press
    SmartDashboard.putData("Shooter/Zero Hood Here",
        new InstantCommand(this::zeroHoodHere).ignoringDisable(true).withName("Zero Hood Here"));
    // live hood kP tuning (temporary): type a value, it is sent to the SparkMax at once.
    // Not saved in the motor: after a reboot the code value (ShooterConstants.Angle) is used again.
    SmartDashboard.putNumber(HOOD_KP_KEY, appliedHoodKp);
    SmartDashboard.putString(HOOD_KP_STATUS_KEY, "kP = " + appliedHoodKp + " (code value)");
    SmartDashboard.putNumber(HOOD_KS_KEY, hoodKs);
  }

  private static final String HOOD_KP_KEY = "Hood Tuning/kP";
  private static final String HOOD_KP_STATUS_KEY = "Hood Tuning/Status";
  private double appliedHoodKp = ShooterConstants.Angle.angleMotorConfig.pid[0].kP();

  private static final String HOOD_KS_KEY = "Hood Tuning/kS (V)";
  private double hoodKs = ShooterConstants.Angle.HOOD_KS_VOLTS;

  private void updateHoodKp() {
    // kS is used in code each loop (no motor config): accept 0..3 V, otherwise show the value in use
    double ks = SmartDashboard.getNumber(HOOD_KS_KEY, hoodKs);
    if (ks != hoodKs) {
      if (ks >= 0 && ks <= 3) {
        hoodKs = ks;
      } else {
        SmartDashboard.putNumber(HOOD_KS_KEY, hoodKs);
        DriverStation.reportWarning("Hood kS " + ks + " rejected: must be 0..3 V", false);
      }
    }
    double kp = SmartDashboard.getNumber(HOOD_KP_KEY, appliedHoodKp);
    if (kp == appliedHoodKp) return;
    if (!(kp > 0 && kp <= 50)) {
      // 0 / blank / negative would switch the hood loop off: refuse and show the value still in use
      SmartDashboard.putNumber(HOOD_KP_KEY, appliedHoodKp);
      SmartDashboard.putString(HOOD_KP_STATUS_KEY, "rejected " + kp + " (must be > 0 and <= 50), kP = " + appliedHoodKp);
      DriverStation.reportWarning("Hood kP " + kp + " rejected: must be > 0 and <= 50", false);
      return;
    }
    var pid = ShooterConstants.Angle.angleMotorConfig.pid[0];
    com.revrobotics.spark.config.SparkMaxConfig cfg = new com.revrobotics.spark.config.SparkMaxConfig();
    cfg.closedLoop.pid(kp, pid.kI(), pid.kD(), com.revrobotics.spark.ClosedLoopSlot.kSlot0);
    com.revrobotics.REVLibError err = ((com.revrobotics.spark.SparkMax) angleMotor).configure(cfg,
        com.revrobotics.ResetMode.kNoResetSafeParameters, com.revrobotics.PersistMode.kNoPersistParameters);
    if (err != com.revrobotics.REVLibError.kOk) {
      // not applied: show the old value again (no retry every loop)
      SmartDashboard.putNumber(HOOD_KP_KEY, appliedHoodKp);
      SmartDashboard.putString(HOOD_KP_STATUS_KEY, "FAILED to send " + kp + " (" + err + "), kP = " + appliedHoodKp);
      DriverStation.reportWarning("Hood kP " + kp + " not applied: " + err, false);
      return;
    }
    appliedHoodKp = kp;
    SmartDashboard.putString(HOOD_KP_STATUS_KEY, "kP = " + kp + " applied");
    System.out.println("Hood kP set to " + kp);
  }



  public void stop() {
    shooterMotorLeft1.stop();
    angleMotor.stop();
    isShooting = false;
  }

  public boolean isAtTargetVelocityLookUp(double targetVelocity) {
    double currentVelocity = shooterMotorLeft1.getCurrentVelocity();
    this.targetVelocity = targetVelocity;
    return Math.abs(currentVelocity - targetVelocity) <= ShooterConstants.Shooter.tolaranceVelocity;
  }

  public boolean isAtTargetVelocity() {
    double currentVelocity = shooterMotorLeft1.getCurrentVelocity();
    return Math.abs(currentVelocity - this.targetVelocity) <= ShooterConstants.Shooter.tolaranceVelocity;
  }

  public double getCurrentVelocity() {
    return shooterMotorLeft1.getCurrentVelocity();
  }

  public void setShooterPower(double power) {
    shooterMotorLeft1.setDuty(power);
  }

  public void setShooterVelocity(double speed) {
    this.targetVelocity = speed;
    shooterMotorLeft1.setVelocity(speed);
  }
  public double getAngleDeg() {
    return Math.toDegrees(angleMotor.getCurrentAngle());
  }

  public void setAngleDeg(double targetAngle) {
    if (!isCalibrated) {
      // zero is unknown -> don't drive the hood (it could run into a hard stop)
      angleMotor.stop();
      return;
    }
    targetAngle = safeAngleRange(targetAngle, ShooterConstants.Angle.minimumDegree,
        ShooterConstants.Angle.maximumDegree);
    this.targetAngle = targetAngle;
    double current = getAngleDeg();
    if (targetAngle <= ShooterConstants.Angle.minimumDegree + 0.5 && current < 2.0) {
      // resting at the 0 deg stop: don't keep pushing into it (with the stronger kP that would heat
      // the motor). Brake mode holds it.
      angleMotor.stop();
      return;
    }
    // static-friction push toward the target, so small corrections don't stall short of it
    double error = targetAngle - current;
    double ff = Math.abs(error) > ShooterConstants.Angle.HOOD_KS_DEADBAND_DEG
        ? Math.copySign(hoodKs, error) : 0.0;
    angleMotor.setPositionVoltage(Math.toRadians(targetAngle), ff);
  }

  private static double safeAngleRange(double targetAngle, double min, double max) {
    return Math.max(min, Math.min(max, targetAngle));
  }

  public boolean attargetAngleLookUp(double targetAngle) {
    return isCalibrated && Math.abs(getAngleDeg() - targetAngle) <= ShooterConstants.Angle.toleranceAngle;
  }

  public boolean attargetAngle() {
    return Math.abs(getAngleDeg() - getTargetAngle()) <= ShooterConstants.Angle.toleranceAngle;
  }

  public void makeAngleToZero(double knownAngle) {
    angleMotor.setEncoderPosition(Math.toRadians(knownAngle));
  }

  public double getAbsoluteAngle() {
    return (Encoder.get() * 360.0) / ((130.0/16.0));
  }

  public void calibrateFromEncoder() {
    if (isCalibrated == false && isEncoderConnected()) {
      
      makeAngleToZero((getAbsoluteAngle() - ShooterConstants.Angle.offsetAngle));
      angleMotor.refresh();
       isCalibrated = true;
    }

  }






  public boolean isEncoderConnected() {
    boolean isConnected = Encoder.isConnected();

    return isConnected;
  }

  public double getTargetAngle() {
    return targetAngle;
  }

  /** Same alignment as before: Right1 Opposed, Left2 Aligned, Right2 Opposed to the leader (ID 20). */
  private void applyFollowers() {
    int leader = ShooterConstants.Shooter.shooterMotorLeft1Config.id;
    ((TalonFX) shooterMotorRight1).setControl(new Follower(leader, MotorAlignmentValue.Opposed));
    ((TalonFX) shooterMotorLeft2).setControl(new Follower(leader, MotorAlignmentValue.Aligned));
    ((TalonFX) shooterMotorRight2).setControl(new Follower(leader, MotorAlignmentValue.Opposed));
  }

  public double getDistanceFromHub() {
    return RobotDataCenter.hubDistance;
  }

  public double getRobotX() {
    return x;
  }

  public double getRobotY() {
    return y;
  }

  @Override
  public void periodic() {
    shooterMotorLeft1.refresh();
    shooterMotorRight1.refresh();
    shooterMotorRight2.refresh();
    shooterMotorLeft2.refresh();
    // a follower that rebooted (brownout / CAN drop) forgets it is a follower -> re-apply
    if (((TalonFX) shooterMotorRight1).hasResetOccurred() | ((TalonFX) shooterMotorLeft2).hasResetOccurred()
        | ((TalonFX) shooterMotorRight2).hasResetOccurred()) {
      applyFollowers();
    }
    angleMotor.refresh();
    updateHoodKp();
    getDistanceFromHub();
    // wait ~2 s after boot for the absolute encoder, then keep retrying until it succeeds
    // (before: one try at cycle 100 only - an unplugged encoder at that moment meant a wrong zero until reboot)
    if (calibrateCycles < 100) {
      calibrateCycles++;
    } else if (!isCalibrated) {
      calibrateFromEncoder();
      // loud warning in the Driver Station every ~5 s while the hood can't be used
      if (!isCalibrated && uncalibratedWarnCycles++ % 250 == 0) {
        DriverStation.reportWarning("HOOD NOT CALIBRATED: absolute encoder (DIO 8) not connected. "
            + "Shooter will not fire. Fix the cable, or rest the hood on its 0 deg stop and press "
            + "SmartDashboard 'Shooter/Zero Hood Here'.", false);
      }
    }

    }

  /** Manual fallback: call ONLY while the hood rests on its 0 deg (straight up) hard stop. */
  public void zeroHoodHere() {
    if (DriverStation.isEnabled()) {
      // a mis-press mid-match would shift the hood zero and wreck every shot - disabled only
      DriverStation.reportWarning("Zero Hood Here ignored: disable the robot first", false);
      return;
    }
    makeAngleToZero(ShooterConstants.Angle.minimumDegree);
    angleMotor.refresh();
    isCalibrated = true;
    DriverStation.reportWarning("Hood zeroed manually at " + ShooterConstants.Angle.minimumDegree + " deg", false);
  }


  @Override
  public void initSendable(SendableBuilder builder) {
    super.initSendable(builder);

    builder.addDoubleProperty("TargetVelocity", () -> this.targetVelocity, null); // read-only (motor rps)
    builder.addDoubleProperty("CurrentVelocity", this::getCurrentVelocity, null);
    builder.addBooleanProperty("isAtTargetVelocity", this::isAtTargetVelocity, null);
    builder.addBooleanProperty("isAtTargetAngle", this::attargetAngle, null);
    builder.addDoubleProperty("CurrentAngle", this::getAngleDeg, null);
    builder.addDoubleProperty("AbsoluteAngle", this::getAbsoluteAngle, null);
    builder.addBooleanProperty("EncoderConnected", this::isEncoderConnected, null);
    builder.addBooleanProperty("HoodCalibrated", () -> isCalibrated, null);
    builder.addDoubleProperty("Distance from Hub", this::getDistanceFromHub, null);
    // builder.addBooleanProperty("stopShooter", this::stopShooterNow, null);
  }
}
