package frc.robot.Auto;

import com.pathplanner.lib.auto.NamedCommands;
import com.pathplanner.lib.events.EventTrigger;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.Trigger;
import frc.robot.RobotDataCenter;
import frc.robot.Subsystems.Intake.IntakeSubsystem;
import frc.robot.Subsystems.Swerve.ChassisSubsystem;

/**
 * Every action that can be used in the PathPlanner app. The names here must match the app exactly.
 * Most actions only raise flags in RobotDataCenter, and the default command of each subsystem
 * does the work, so they can run while the robot is following a path.
 * AimAndShoot* use the chassis: put them between paths in an auto, never as a marker on a path.
 */
public final class AutoCommands {
  private static final double SHOOT_SECONDS = 2.5;
  private static final double LONG_SHOOT_SECONDS = 3.5;

  private AutoCommands() {}

  /** Must be called before the auto chooser is built. */
  public static void register(ChassisSubsystem chassis, IntakeSubsystem intake) {
    // intake
    NamedCommands.registerCommand("IntakeStart", intake(true, true));
    NamedCommands.registerCommand("IntakeStop", intake(true, false));
    NamedCommands.registerCommand("IntakeClose", intake(false, false));
    NamedCommands.registerCommand("OpenIntake", intake(true, true)); // old name

    // shooter
    NamedCommands.registerCommand("SpinUp", Commands.runOnce(() -> RobotDataCenter.spinUpShooter = true));
    NamedCommands.registerCommand("StopShooting", Commands.runOnce(AutoCommands::stopShooting));
    NamedCommands.registerCommand("AimAndShoot", new AimAndShoot(chassis).withTimeout(SHOOT_SECONDS));
    NamedCommands.registerCommand("AimAndShootLong", new AimAndShoot(chassis).withTimeout(LONG_SHOOT_SECONDS));

    // used by the old "RRR" test path
    new EventTrigger("OpenIntake").whileTrue(new openIntake(intake));

    // never keep the flywheel spinning into teleop if auto was cut in the middle
    new Trigger(DriverStation::isTeleopEnabled)
        .onTrue(Commands.runOnce(() -> RobotDataCenter.spinUpShooter = false));
  }

  private static Command intake(boolean open, boolean spin) {
    return Commands.runOnce(() -> {
      RobotDataCenter.openIntake = open;
      RobotDataCenter.spinIntake = spin;
    });
  }

  private static void stopShooting() {
    RobotDataCenter.iWantToShoot = false;
    RobotDataCenter.spinUpShooter = false;
  }
}
