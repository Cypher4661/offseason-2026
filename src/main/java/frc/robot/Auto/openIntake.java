package frc.robot.Auto;

import edu.wpi.first.wpilibj2.command.Command;
import frc.robot.Subsystems.Intake.IntakeSubsystem;

public class openIntake extends Command {
  /** Creates a new openIntake. */
  private final IntakeSubsystem intake;
  public openIntake(IntakeSubsystem IntakeSubsystem) {
    this.intake = IntakeSubsystem;
    // (not used by autos any more - RobotContainer uses the OpenIntake flag command instead)
    addRequirements(intake); // without this it fought the default intakeCommand over the same motors
  }

  // Called when the command is initially scheduled.
  @Override
  public void initialize() {}

  // Called every time the scheduler runs while the command is scheduled.
  @Override
  public void execute() {
    intake.setOpeningMotorPosition(Math.toRadians(120));
    intake.setLeftMotorPower(-0.4);
  }

  // Called once the command ends or is interrupted.
  @Override
  public void end(boolean interrupted) {
    intake.setLeftMotorPower(0);
  }

  // Returns true when the command should end.
  @Override
  public boolean isFinished() {
    return false;
  }
}
