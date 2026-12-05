package frc.robot.Commands.Shooter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import frc.robot.Subsystems.Shooter.ShooterConstants;

/**
 * Minimal shooter test (CustomState = SHOOT_TEST).
 *
 * The tester types only "Shot Test/Distance (m)" on the dashboard (or turns on
 * "Shot Test/Use Robot Distance"). Speed and hood come from the website tables, plus a trim
 * set with the driver D-pad. After each burst the driver presses X / B / Y (in / short / long)
 * and one CSV row is written to the roboRIO: /home/lvuser/shot_log.csv
 *
 * Distance 0 = flywheel off and hood = the hood trim only (used to check the hood angle).
 */
public final class ShotTester {
  public static final double RPS_STEP = 1.0;
  public static final double HOOD_STEP = 1.0;
  private static final String CSV = RobotBase.isReal() ? "/home/lvuser/shot_log.csv" : "shot_log.csv";
  private static final String HEADER =
      "time,distance_m,hood_deg,target_rps,min_rps_in_burst,rps_trim,hood_trim,result";

  private static double rpsTrim = 0;
  private static double hoodTrim = 0;
  private static double lastTypedDistance = -1;
  private static double distance = 0;
  private static double targetRps = 0;
  private static double targetHood = 0;
  private static boolean fired = false;
  private static double minRps = Double.NaN;
  private static int logged = 0;

  private ShotTester() {}

  /** Call once at startup so the "Shot Test" entries show on the dashboard right away. */
  public static void init() {}

  static {
    SmartDashboard.putNumber("Shot Test/Distance (m)", 0.0);
    SmartDashboard.putBoolean("Shot Test/Use Robot Distance", false);
    publish("");
  }

  /** Called every loop by ShooterCommand while in SHOOT_TEST. */
  static void update(double robotShooterDistance) {
    boolean useRobot = SmartDashboard.getBoolean("Shot Test/Use Robot Distance", false);
    double typed = Math.max(0, SmartDashboard.getNumber("Shot Test/Distance (m)", 0.0));
    if (!useRobot && typed != lastTypedDistance) {
      // new distance -> start again from the website values
      lastTypedDistance = typed;
      rpsTrim = 0;
      hoodTrim = 0;
    }
    distance = useRobot ? robotShooterDistance : typed;

    double baseRps = 0, baseHood = 0;
    if (distance > 0) {
      baseRps = ShooterConstants.velocityLookup.distanceToVelocity.get(distance);
      baseHood = ShooterConstants.ShooterLookup.distanceToAngleDeg.get(distance);
    }
    targetRps = distance > 0 ? MathUtil.clamp(baseRps + rpsTrim, 0, 90) : 0;
    targetHood = MathUtil.clamp(baseHood + hoodTrim, ShooterConstants.Angle.minimumDegree,
        ShooterConstants.Angle.maximumDegree);
    publish(null);
  }

  /** Called every loop by ShooterCommand: track the lowest flywheel speed while feeding. */
  static void track(boolean feeding, double currentRps) {
    if (feeding) {
      fired = true;
      minRps = Double.isNaN(minRps) ? currentRps : Math.min(minRps, currentRps);
    }
  }

  static double targetRps() { return targetRps; }
  static double targetHood() { return targetHood; }

  // ---- driver buttons (bound in RobotContainer, active only in SHOOT_TEST) ----
  public static void rpsUp()    { rpsTrim += RPS_STEP; }
  public static void rpsDown()  { rpsTrim -= RPS_STEP; }
  public static void hoodUp()   { hoodTrim = MathUtil.clamp(hoodTrim + HOOD_STEP, -29, 29); }
  public static void hoodDown() { hoodTrim = MathUtil.clamp(hoodTrim - HOOD_STEP, -29, 29); }

  public static void markIn()    { log("in"); }
  public static void markShort() { log("short"); }
  public static void markLong()  { log("long"); }
  /** Marks the previous row as a mistake (the row stays; the import skips it). */
  public static void undo()      { write("undo"); logged = Math.max(0, logged - 1); publish("last row cancelled"); }

  private static void log(String result) {
    if (!fired) {
      publish("no shot since the last mark - nothing logged");
      return;
    }
    write(result);
    logged++;
    publish(String.format("%.2f m | %.1f rps | hood %.1f | %s", distance, targetRps, targetHood, result));
    fired = false;
    minRps = Double.NaN;
  }

  private static void write(String result) {
    File f = new File(CSV);
    boolean newFile = !f.exists();
    try (FileWriter w = new FileWriter(f, true)) {
      if (newFile) w.write(HEADER + "\n");
      w.write(String.format("%s,%.2f,%.1f,%.2f,%s,%.1f,%.1f,%s%n",
          LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), distance, targetHood, targetRps,
          Double.isNaN(minRps) ? "" : String.format("%.2f", minRps), rpsTrim, hoodTrim, result));
    } catch (IOException e) {
      publish("could not write " + CSV + ": " + e.getMessage());
    }
    System.out.println("SHOT," + result + "," + distance + "," + targetHood + "," + targetRps + "," + minRps);
  }

  private static void publish(String last) {
    SmartDashboard.putString("Shot Test/Now",
        String.format("%.2f m | %.1f rps | hood %.1f  (trim %+.0f rps, %+.0f deg)",
            distance, targetRps, targetHood, rpsTrim, hoodTrim));
    if (last != null) SmartDashboard.putString("Shot Test/Last", last);
    SmartDashboard.putNumber("Shot Test/Shots logged", logged);
  }
}
