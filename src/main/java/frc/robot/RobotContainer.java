package frc.robot;

import frc.robot.Auto.openIntake;
import frc.robot.Commands.Indexer.indexerKickerCommand;
import frc.robot.Commands.Intake.intakeCommand;
import frc.robot.Commands.Shooter.ShooterCommand;
import frc.robot.Commands.Shooter.ShotTester;
import edu.wpi.first.wpilibj2.command.button.Trigger;
import frc.robot.Commands.Shooter.pidshooter;
import frc.robot.Commands.Swerve.ChassisDrive;
import frc.robot.Subsystems.Swerve.ChassisSubsystem;
import frc.robot.Subsystems.vision.Vision2DConfidence;
import frc.robot.Subsystems.vision.Vision2DSubsystem;

import com.pathplanner.lib.auto.AutoBuilder;
import com.pathplanner.lib.auto.NamedCommands;
import com.pathplanner.lib.events.EventTrigger;

import edu.wpi.first.util.sendable.Sendable;
import edu.wpi.first.util.sendable.SendableBuilder;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.InstantCommand;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Subsystems.Shooter.ShooterSubsystem;
import frc.robot.Subsystems.Indexer.IndexerSubsystem;
import frc.robot.Subsystems.Intake.IntakeSubsystem;
import frc.robot.Subsystems.Shooter.KickerSubsystem;
public class RobotContainer implements Sendable{
  public static ChassisSubsystem chassis = new ChassisSubsystem();
  public CommandXboxController DriveController = new CommandXboxController(0);
  public  CommandXboxController pidshooter = new CommandXboxController(1);
  
  public static Vision2DSubsystem Vision2DTag;
  public static Vision2DConfidence visionConfidence;
  private final ShooterSubsystem shooter;
  private final KickerSubsystem kicker;
  private final IntakeSubsystem intake;
  private final IndexerSubsystem indexer;
  public static Robot robot;
  
  public static double CYCLE_TIME = 0.02;


  private final SendableChooser<Command> autoChooser;
  




  public RobotContainer() {
    configureBindings();
    // Named commands / event triggers MUST be registered before any auto is built,
    // otherwise PathPlanner builds the autos without them.
    registerAutoCommands();
    autoChooser = AutoBuilder.buildAutoChooser("RRR"); // default = the auto that always ran before
    SmartDashboard.putData("Auto Chooser", autoChooser);
    SmartDashboard.putData("Scheduler", CommandScheduler.getInstance());
    SmartDashboard.putData("RobotContainer", this);
    Vision2DTag = new Vision2DSubsystem(Constants.VisionConstants.flywheelCameraTag, chassis);
    visionConfidence = new Vision2DConfidence(Vision2DTag, Vision2DTag, chassis);
    shooter = new ShooterSubsystem();
    kicker = new KickerSubsystem();
    intake = new IntakeSubsystem();
    indexer = new IndexerSubsystem();
    chassis.setDefaultCommand(new ChassisDrive(chassis, DriveController));
    shooter.setDefaultCommand(new ShooterCommand(shooter));
    //shooter.setDefaultCommand(new pidshooter(shooter, pidshooter));
    indexer.setDefaultCommand(new indexerKickerCommand(indexer, kicker));
    intake.setDefaultCommand(new intakeCommand(intake));
  }

  /**
   * Auto commands only set the same flags the driver buttons set, and finish at once, so they never
   * fight the default commands and never block a sequential auto.
   *  - "OpenIntake": open + spin the intake (also fired by the "OpenIntake" event marker in Tast.path)
   *  - "CloseIntake": close + stop the intake
   *  - "Shoot" / "StopShoot": turn shoot mode on / off. The shooter feeds by itself once speed, hood
   *    and aim are OK. NOTE: in auto the chassis does not turn to the hub - end the path facing it.
   */
  private void registerAutoCommands() {
    NamedCommands.registerCommand("OpenIntake", setFlags(true, true));
    NamedCommands.registerCommand("CloseIntake", setFlags(false, false));
    NamedCommands.registerCommand("Shoot", Commands.runOnce(() -> RobotDataCenter.iWantToShoot = true));
    NamedCommands.registerCommand("StopShoot", Commands.runOnce(() -> RobotDataCenter.iWantToShoot = false));
    new EventTrigger("OpenIntake").onTrue(setFlags(true, true));
  }

  private static Command setFlags(boolean open, boolean spin) {
    return Commands.runOnce(() -> {
      RobotDataCenter.openIntake = open;
      RobotDataCenter.spinIntake = spin;
    });
  }

  private void configureBindings() {
    DriveController.rightBumper().onTrue(new InstantCommand(() -> {RobotDataCenter.iWantToShoot = !RobotDataCenter.iWantToShoot;}));
    DriveController.leftBumper().onTrue(new InstantCommand(() -> {RobotDataCenter.openIntake = !RobotDataCenter.openIntake;}));
    DriveController.a().onTrue(new InstantCommand(() -> {RobotDataCenter.spinIntake = !RobotDataCenter.spinIntake;}));
    DriveController.back().onTrue(new InstantCommand(() -> chassis.setZeroHeading()));

    // ---- shooter test (only while CustomState = SHOOT_TEST) ----
    // D-pad up/down = speed +/-1 rps, right/left = hood +/-1 deg,
    // X = went in, B = short, Y = long (writes one row to /home/lvuser/shot_log.csv), Start = cancel last row
    ShotTester.init();
    Trigger test = new Trigger(() -> RobotDataCenter.castomState == RobotDataCenter.CastomState.SHOOT_TEST);
    DriveController.povUp().and(test).onTrue(Commands.runOnce(ShotTester::rpsUp).ignoringDisable(true));
    DriveController.povDown().and(test).onTrue(Commands.runOnce(ShotTester::rpsDown).ignoringDisable(true));
    DriveController.povRight().and(test).onTrue(Commands.runOnce(ShotTester::hoodUp).ignoringDisable(true));
    DriveController.povLeft().and(test).onTrue(Commands.runOnce(ShotTester::hoodDown).ignoringDisable(true));
    DriveController.x().and(test).onTrue(Commands.runOnce(ShotTester::markIn).ignoringDisable(true));
    DriveController.b().and(test).onTrue(Commands.runOnce(ShotTester::markShort).ignoringDisable(true));
    DriveController.y().and(test).onTrue(Commands.runOnce(ShotTester::markLong).ignoringDisable(true));
    DriveController.start().and(test).onTrue(Commands.runOnce(ShotTester::undo).ignoringDisable(true));
  }

  public Command getAutonomousCommand() {
    return autoChooser.getSelected();
  }

  @Override
  public void initSendable(SendableBuilder builder) {
    builder.setSmartDashboardType("RobotContainer");
    builder.addBooleanProperty("isRed", () -> RobotDataCenter.getIsRed(), null);
    builder.addStringProperty("iWantToShoot", () -> String.valueOf(RobotDataCenter.iWantToShoot), null);
    builder.addStringProperty("isShootingHeadingOK", () -> String.valueOf(RobotDataCenter.isShootingHeadingOK), null);
    builder.addStringProperty("isReadyToShoot", () -> String.valueOf(RobotDataCenter.isReadyToShoot), null);
    builder.addStringProperty("openIntake", () -> String.valueOf(RobotDataCenter.openIntake), null);
    builder.addStringProperty("spinIntake", () -> String.valueOf(RobotDataCenter.spinIntake), null);

  }
}


