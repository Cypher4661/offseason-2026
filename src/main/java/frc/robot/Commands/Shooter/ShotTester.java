package frc.robot.Commands.Shooter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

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
 * "Shot Test/Hood Override (deg)" >= 0 sets the hood angle directly (table and hood trim ignored); -1 = off.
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
  private static boolean hoodOverrideOn = false;
  private static boolean fired = false;
  private static double minRps = Double.NaN;
  private static int logged = 0;

  private ShotTester() {}

  /** Call once at startup so the "Shot Test" entries show on the dashboard right away. */
  public static void init() {}

  static {
    SmartDashboard.putNumber("Shot Test/Distance (m)", 0.0);
    SmartDashboard.putBoolean("Shot Test/Use Robot Distance", false);
    SmartDashboard.putNumber("Shot Test/Hood Override (deg)", -1.0);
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
    // Hood Override >= 0 sets the hood angle directly (table and D-pad hood trim ignored); -1 = off
    double hoodOverride = SmartDashboard.getNumber("Shot Test/Hood Override (deg)", -1.0);
    hoodOverrideOn = hoodOverride >= 0;
    targetHood = MathUtil.clamp(hoodOverrideOn ? hoodOverride : baseHood + hoodTrim,
        ShooterConstants.Angle.minimumDegree, ShooterConstants.Angle.maximumDegree);
    publish(null);
  }

  /** Loops of feeding (20 ms each) before a burst counts as fired: 0.2 s. */
  private static final int MIN_FEED_LOOPS = 10;
  private static int feedLoops = 0;
  // values snapshotted when the burst started, so a D-pad change before the X/B/Y mark doesn't change the row
  private static double shotDistance = 0, shotRps = 0, shotHood = 0, shotRpsTrim = 0, shotHoodTrim = 0;

  /**
   * Called every loop by ShooterCommand while shoot mode (RB) is on.
   * feeding = the feeder runs this loop. Once a burst started, the lowest flywheel speed is tracked for as
   * long as shoot mode stays on (also while the feeder pauses because the speed sagged out of tolerance),
   * so the real drop is measured.
   */
  static void track(boolean feeding, double currentRps) {
    if (feeding) {
      if (feedLoops == 0) {
        shotDistance = distance; shotRps = targetRps; shotHood = targetHood;
        shotRpsTrim = rpsTrim; shotHoodTrim = hoodOverrideOn ? 0 : hoodTrim;
      }
      feedLoops++;
      if (feedLoops >= MIN_FEED_LOOPS) fired = true;
      tracking = true;
    }
    if (tracking) {
      minRps = Double.isNaN(minRps) ? currentRps : Math.min(minRps, currentRps);
    }
  }

  private static boolean tracking = false;

  /** Shoot mode turned off: stop tracking so the next spin-up isn't counted as a speed drop. */
  static void idle() {
    tracking = false;
  }

  static double targetRps() { return targetRps; }
  static double targetHood() { return targetHood; }

  // ---- driver buttons (bound in RobotContainer, active only in SHOOT_TEST) ----
  public static void rpsUp()    { rpsTrim = MathUtil.clamp(rpsTrim + RPS_STEP, -30, 30); }
  public static void rpsDown()  { rpsTrim = MathUtil.clamp(rpsTrim - RPS_STEP, -30, 30); }
  public static void hoodUp()   { hoodTrim = MathUtil.clamp(hoodTrim + HOOD_STEP, -29, 29); }
  public static void hoodDown() { hoodTrim = MathUtil.clamp(hoodTrim - HOOD_STEP, -29, 29); }

  public static void markIn()    { log("in"); }
  public static void markShort() { log("short"); }
  public static void markLong()  { log("long"); }
  /** Marks the previous row as a mistake (the row stays; the import skips it). */
  public static void undo() {
    if (logged == 0) {
      publish("nothing to cancel");
      return;
    }
    write("undo");
    logged--;
    publish("last row cancelled");
  }

  private static void log(String result) {
    if (!fired) {
      publish("no shot since the last mark - nothing logged");
      return;
    }
    write(result);
    logged++;
    publish(String.format(Locale.ROOT, "%.2f m | %.1f rps | hood %.1f | %s", shotDistance, shotRps, shotHood, result));
    fired = false;
    feedLoops = 0;
    minRps = Double.NaN;
  }

  private static void write(String result) {
    File f = new File(CSV);
    boolean newFile = !f.exists();
    try (FileWriter w = new FileWriter(f, true)) {
      if (newFile) w.write(HEADER + "\n");
      w.write(String.format(Locale.ROOT, "%s,%.2f,%.1f,%.2f,%s,%.1f,%.1f,%s%n",
          LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), shotDistance, shotHood, shotRps,
          Double.isNaN(minRps) ? "" : String.format(Locale.ROOT, "%.2f", minRps), shotRpsTrim, shotHoodTrim, result));
    } catch (IOException e) {
      publish("could not write " + CSV + ": " + e.getMessage());
    }
    System.out.println("SHOT," + result + "," + shotDistance + "," + shotHood + "," + shotRps + "," + minRps);
  }

  private static void publish(String last) {
    SmartDashboard.putString("Shot Test/Now",
        hoodOverrideOn
            ? String.format(Locale.ROOT, "%.2f m | %.1f rps | hood %.1f OVERRIDE  (trim %+.0f rps)",
                distance, targetRps, targetHood, rpsTrim)
            : String.format(Locale.ROOT, "%.2f m | %.1f rps | hood %.1f  (trim %+.0f rps, %+.0f deg)",
                distance, targetRps, targetHood, rpsTrim, hoodTrim));
    if (last != null) SmartDashboard.putString("Shot Test/Last", last);
    SmartDashboard.putNumber("Shot Test/Shots logged", logged);
  }
}
