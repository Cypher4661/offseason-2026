package frc.robot.Auto;

import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.wpilibj2.command.Command;
import frc.robot.RobotDataCenter;
import frc.robot.Subsystems.Swerve.ChassisSubsystem;

/**
 * Auto shooting: stands still, turns the back of the robot to our hub and asks to shoot.
 * The shooter and indexer default commands do the rest. Use with a timeout.
 */
public class AimAndShoot extends Command {
  private final ChassisSubsystem chassis;

  public AimAndShoot(ChassisSubsystem chassis) {
    this.chassis = chassis;
    addRequirements(chassis);
  }

  @Override
  public void initialize() {
    RobotDataCenter.iWantToShoot = true;
  }

  @Override
  public void execute() {
    // zero speeds: setvelocities adds the aim rotation while iWantToShoot is on
    chassis.setvelocities(new ChassisSpeeds());
  }

  @Override
  public void end(boolean interrupted) {
    RobotDataCenter.iWantToShoot = false;
    RobotDataCenter.spinUpShooter = false;
    chassis.stopChassis();
  }
}
