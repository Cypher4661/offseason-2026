package frc.robot.Commands.Shooter;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.filter.Debouncer;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.util.sendable.SendableBuilder;
import edu.wpi.first.wpilibj.RobotController;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import frc.robot.RobotContainer;
import frc.robot.RobotDataCenter;
import frc.robot.Subsystems.Shooter.ShooterSubsystem;
import frc.robot.Subsystems.Shooter.KickerSubsystem;
import frc.robot.Subsystems.Shooter.ShooterConstants;

public class ShooterCommand extends Command {
  private final ShooterSubsystem shooter;

  private final Debouncer readyDebouncer =
      new Debouncer(ShooterConstants.Shooter.READY_DEBOUNCE_SEC, Debouncer.DebounceType.kRising);
  double targetSpeed = 0;
  double targetAngle = 0;
  Pose2d pose;
  ChassisSpeeds speeds;
  private boolean iWantToShoot;

  public ShooterCommand(ShooterSubsystem shooter) {
    super();
    this.shooter = shooter;
    addRequirements(shooter);
    SmartDashboard.putData("Shooter Command", this);
  }

  /** Distance the lookup tables expect: shooter exit -> hub centre (the website's definition). */
  public static double shooterDistance(double robotCentreToHub) {
    return Math.max(0.0, robotCentreToHub - ShooterConstants.Shooter.EXIT_BEHIND_CENTER_M);
  }

  @Override
  public void execute() {
    iWantToShoot = RobotDataCenter.iWantToShoot;
    boolean testMode = RobotDataCenter.castomState == RobotDataCenter.CastomState.SHOOT_TEST;
    if (testMode) {
      // keep the dashboard line live even before RB is pressed
      ShotTester.update(shooterDistance(RobotDataCenter.hubDistance));
    }

    if (RobotDataCenter.castomState == RobotDataCenter.CastomState.EMERGENCY_STOP) {
      // everything off (coast), never ready
      shooter.stop();
      targetSpeed = 0.0;
      targetAngle = ShooterConstants.Angle.minimumDegree;
      RobotDataCenter.state = RobotDataCenter.State.NONE;
      RobotDataCenter.isReadyToShoot = false;
      readyDebouncer.calculate(false);
      return;
    }

    if (!iWantToShoot) {
      if (testMode) ShotTester.idle();
      targetAngle = ShooterConstants.Angle.minimumDegree;
      targetSpeed = 0.0;
      shooter.setShooterVelocity(targetSpeed);
      shooter.setAngleDeg(targetAngle);
      RobotDataCenter.isReadyToShoot = false;
      readyDebouncer.calculate(false);
      return;
    }

    switch (RobotDataCenter.castomState) {
      case SHOOT_TOWER:
        targetSpeed = ShooterConstants.Shooter.TOWER_RPS;
        targetAngle = ShooterConstants.Shooter.TOWER_HOOD_DEG;
        RobotDataCenter.state = RobotDataCenter.State.SHOOT_TOWER;
        break;
      case SHOOT_TEST:
        // distance typed on the dashboard (or the robot's own) -> website tables + D-pad trim
        targetSpeed = ShotTester.targetRps();
        targetAngle = ShotTester.targetHood();
        RobotDataCenter.state = RobotDataCenter.State.SHOOT_TEST;
        break;
      case NONE:
      default: {
        double dist = shooterDistance(RobotDataCenter.hubDistance);
        if (RobotDataCenter.area != RobotDataCenter.Area.ALLIANCE) {
          // delivery: lob toward our zone, 1.5 m past the hub
          dist += 1.5;
          RobotDataCenter.state = RobotDataCenter.State.SHOOT_DELIVERY;
        } else {
          RobotDataCenter.state = RobotDataCenter.State.SHOOT_HUB;
        }
        targetSpeed = ShooterConstants.velocityLookup.distanceToVelocity.get(dist);
        targetAngle = ShooterConstants.ShooterLookup.distanceToAngleDeg.get(dist);
        break;
      }
    }

    // clamp to the hood's real range BEFORE commanding and checking, otherwise a target outside
    // 0-29 is cut by setAngleDeg but the "at angle" check compares to the unclamped value -> never ready
    targetAngle = MathUtil.clamp(targetAngle, ShooterConstants.Angle.minimumDegree,
        ShooterConstants.Angle.maximumDegree);
    shooter.setShooterVelocity(targetSpeed);
    shooter.setAngleDeg(targetAngle);

    // keep the flywheel spinning while our hub is inactive, but don't feed into it:
    // the robot can fire the moment our shift starts. Delivery / test shots are not gated.
    boolean hubShot = RobotDataCenter.state == RobotDataCenter.State.SHOOT_HUB
        || RobotDataCenter.state == RobotDataCenter.State.SHOOT_TOWER;
    boolean hubOk = !hubShot || RobotDataCenter.isHubActive();
    // speed must stay in tolerance for READY_DEBOUNCE_SEC (no flicker while it overshoots/sags)
    boolean speedOk = readyDebouncer.calculate(targetSpeed > 0 && shooter.isAtTargetVelocityLookUp(targetSpeed));
    RobotDataCenter.isReadyToShoot = speedOk && shooter.attargetAngleLookUp(targetAngle) && hubOk;
    if (testMode) {
      // in SHOOT_TEST the feeder runs exactly when isReadyToShoot is true (no aim requirement)
      ShotTester.track(RobotDataCenter.isReadyToShoot, shooter.getCurrentVelocity());
    }
  }

  @Override
  public void end(boolean interrupted) {

  }

  @Override
  public boolean isFinished() {
    return false;
  }

  @Override
  public void initSendable(SendableBuilder builder) {
    super.initSendable(builder);
    // used only in CustomState = SHOOT_TEST
    // SHOOT_TEST inputs live under "Shot Test" (see ShotTester)
    builder.addDoubleProperty("Target Motor RPS", () -> targetSpeed, null);
    builder.addDoubleProperty("Target Hood Deg", () -> targetAngle, null);
    builder.addDoubleProperty("Shooter Distance", () -> shooterDistance(RobotDataCenter.hubDistance), null);
  }
}
