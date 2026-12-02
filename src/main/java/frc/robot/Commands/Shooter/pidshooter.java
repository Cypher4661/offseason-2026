// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.Commands.Shooter;

import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.RobotContainer;
import frc.robot.Subsystems.Shooter.ShooterSubsystem;

/* You should consider using the more terse Command factories API instead https://docs.wpilib.org/en/stable/docs/software/commandbased/organizing-command-based.html#defining-commands */
public class pidshooter extends Command {
  private final ShooterSubsystem shooter;
  private final double targetPower;
  public  CommandXboxController pidcontroller = new CommandXboxController(2);

  /** Creates a new pidshooter. targetPower is duty cycle from -1.0 to 1.0. */
  public pidshooter(ShooterSubsystem shooter) {
    this.shooter = shooter;
    this.targetPower = pidcontroller.getRightY();
    addRequirements(shooter);
  }

  @Override
  public void initialize() {}

  // Called every time the scheduler runs while the command is scheduled.
  @Override
  public void execute() {
        shooter.setShooterPower(targetPower);
  }
  // Called once the command ends or is interrupted.
  @Override
  public void end(boolean interrupted) {
    shooter.setShooterPower(0);
  }

  // Returns true when the command should end.
  @Override
  public boolean isFinished() {
    return false;
  }
}
