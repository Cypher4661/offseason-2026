package frc.robot;

import frc.robot.Auto.AimAndShoot;
import frc.robot.Auto.openIntake;
import frc.robot.Commands.Indexer.indexerKickerCommand;
import frc.robot.Commands.Intake.intakeCommand;
import frc.robot.Commands.Shooter.ShooterCommand;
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
    
  

    new EventTrigger("OpenIntake").whileTrue(new openIntake(intake));
    NamedCommands.registerCommand("OpenIntake", new openIntake(intake));
    // only raise flags, so the intake default command keeps running the mechanism
    NamedCommands.registerCommand("IntakeStart", Commands.runOnce(() -> {
      RobotDataCenter.openIntake = true;
      RobotDataCenter.spinIntake = true;
    }));
    NamedCommands.registerCommand("AimAndShootPreload", new AimAndShoot(chassis).withTimeout(2.0));
    NamedCommands.registerCommand("AimAndShoot", new AimAndShoot(chassis).withTimeout(2.5));

    // must be built after every named command is registered, otherwise the autos load without them
    autoChooser = AutoBuilder.buildAutoChooser();
    SmartDashboard.putData("Auto Chooser", autoChooser);
  }

  private void configureBindings() {
    DriveController.rightBumper().toggleOnTrue(new InstantCommand(() -> {RobotDataCenter.iWantToShoot = !RobotDataCenter.iWantToShoot;}));
    DriveController.leftBumper().toggleOnTrue(new InstantCommand(() -> {RobotDataCenter.openIntake = !RobotDataCenter.openIntake;}));
    DriveController.a().toggleOnTrue(new InstantCommand(() -> {RobotDataCenter.spinIntake = !RobotDataCenter.spinIntake;}));
    DriveController.back().toggleOnTrue(new InstantCommand(() -> chassis.setZeroHeading()));
    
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


