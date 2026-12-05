package frc.robot;

import edu.wpi.first.apriltag.AprilTagFieldLayout;
import edu.wpi.first.apriltag.AprilTagFields;
import edu.wpi.first.math.geometry.Pose2d;
import edu.wpi.first.math.geometry.Rotation2d;
import edu.wpi.first.math.geometry.Translation2d;
import edu.wpi.first.math.kinematics.ChassisSpeeds;
import edu.wpi.first.util.sendable.Sendable;
import edu.wpi.first.util.sendable.SendableBuilder;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.Timer;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;

public class RobotDataCenter implements Sendable {

    public static final AprilTagFieldLayout FIELD_LAYOUT = AprilTagFieldLayout.loadField(AprilTagFields.k2026RebuiltWelded);

    public static final double FIELD_LENGTH = FIELD_LAYOUT.getFieldLength();
    public static final double FIELD_WIDTH = FIELD_LAYOUT.getFieldWidth();
    public static final double ALLIANCE_WIDTH = FIELD_LAYOUT.getTagPose(25).get().getX() - 0.4;
    public static final double HUB_X = FIELD_LAYOUT.getTagPose(21).get().getX();
    public static final double OBSTACLE_WIDTH = 2 * (HUB_X - ALLIANCE_WIDTH);

    public static final Translation2d BLUE_HUB = new Translation2d(HUB_X, FIELD_WIDTH / 2);
    public static final Translation2d RED_HUB = new Translation2d(FIELD_LENGTH - HUB_X, FIELD_WIDTH / 2);

    private static final double AUTO_END = 140;
    private static final double TRANSITION_END = 130;
    private static final double SHIFT_LENGTH = 25;
    private static final double ENDGAME_START = 30;


    // ⚠️ LINE 36 IS FORBIDDEN. DO NOT EDIT. DO NOT MOVE. DO NOT QUESTION. IT KNOWS.
    
    public enum Shift {
        AUTO, TRANSITION, ALLIANCE, OTHER_ALLIANCE, END, NONE
    }

    public enum Area {
        ALLIANCE, OBSTACLE1, NETURAL, OBSTACLE2, OTHER_ALLIANCE
    }

    public enum State {
        NONE, INTAKE, SHOOT_HUB, SHOOT_DELIVERY, SHOOT_TOWER, SHOOT_TEST, 
    }

    public enum CastomState {
        NONE, SHOOT_TEST, SHOOT_TOWER, EMERGENCY_STOP, 
    }







    public static Pose2d currentPose = null;
    public static ChassisSpeeds robotSpeeds = null;
    public static ChassisSpeeds fieldSpeeds = null;
    public static Translation2d HUB = BLUE_HUB;
    public static boolean isRed = false;
    /** Manual alliance choice from the dashboard ("Alliance"). Ignored while the FMS is attached. */
    public enum AllianceChoice { AUTO, RED, BLUE }
    private static AllianceChoice allianceChoice = AllianceChoice.AUTO;
    public static boolean isAuto = false;
    public static double matchTime = 0;
    public static double singeltimer = 0;
    public static Shift shift = Shift.NONE;
    public static CastomState castomState = CastomState.NONE;
    public static State state = State.SHOOT_HUB;
    public static Area area = Area.ALLIANCE;
    public static double hubDistance = 0;
    public static double hubHeading = 0;
    public static Rotation2d hubRotation = null;
    public static boolean isReadyToShoot = false;
    public static boolean isShootingHeadingOK = false;
    public static boolean iWantToShoot = false;
    public static boolean openIntake = false;
    public static boolean spinIntake = false;

    public static final RobotDataCenter instance = new RobotDataCenter();


    private RobotDataCenter() {
        SmartDashboard.putData("Robot Data Center", this);
    }

    public static void setRobotPoseAndSpeeds(Pose2d pose, ChassisSpeeds speeds) {
        // alliance: AUTO = from the Driver Station; RED/BLUE = forced from the dashboard "Alliance" chooser.
        // In a real match (FMS attached) the FMS always wins. Auto path flipping still uses the Driver Station.
        if (allianceChoice == AllianceChoice.AUTO || DriverStation.isFMSAttached()) {
            DriverStation.getAlliance().ifPresent(a -> setRed(a == DriverStation.Alliance.Red));
        } else {
            setRed(allianceChoice == AllianceChoice.RED);
        }
        robotSpeeds = speeds;
        fieldSpeeds = ChassisSpeeds.fromRobotRelativeSpeeds(speeds, pose.getRotation());
        matchTime = Timer.getMatchTime();
        isAuto = DriverStation.isAutonomous();
        setPose(pose);

        if (isAuto) {
            shift = Shift.AUTO;
            singeltimer = matchTime;
            return;
        }

        if (matchTime > TRANSITION_END) {
            shift = Shift.TRANSITION;
            singeltimer = matchTime - TRANSITION_END;
            return;
        }

        if (matchTime <= ENDGAME_START && !isAuto) {
            shift = Shift.END;
            singeltimer = matchTime;
            return;
        }

     

       
        // REBUILT game data: one letter, the alliance whose hub goes INACTIVE FIRST ('R' / 'B').
        // That alliance's hub is active in shifts 2 and 4; the other alliance's in shifts 1 and 3.
        // No valid data (practice, no FMS yet) -> treat the hub as active (fail open).
        String gameData = DriverStation.getGameSpecificMessage();
        if (gameData == null || gameData.isEmpty() || (gameData.charAt(0) != 'R' && gameData.charAt(0) != 'B')) {
            shift = Shift.NONE;
            return;
        }
        boolean inactiveFirstIsRed = gameData.charAt(0) == 'R';

        if (matchTime > ENDGAME_START && matchTime <= TRANSITION_END) {
            int shiftIndex = Math.min(3, (int)((TRANSITION_END - matchTime) / SHIFT_LENGTH)); // 0..3 = shift 1..4
            boolean weAreInactiveFirst = (isRed == inactiveFirstIsRed);
            boolean ourHubActive = weAreInactiveFirst ? (shiftIndex % 2 == 1) : (shiftIndex % 2 == 0);

            shift = ourHubActive ? Shift.ALLIANCE : Shift.OTHER_ALLIANCE;
            singeltimer = (matchTime - ENDGAME_START) % SHIFT_LENGTH;
        }


    }

    public static boolean canShootHub() {
        return castomState != CastomState.EMERGENCY_STOP;
    }

    public static boolean isHubActive() {
        return shift != Shift.OTHER_ALLIANCE;
    }

    public static void setPose(Pose2d pose) {
        currentPose = pose;
        double x = isRed ? FIELD_LENGTH - pose.getX() : pose.getX();

        if (x < ALLIANCE_WIDTH) area = Area.ALLIANCE;
        else if (x < ALLIANCE_WIDTH + OBSTACLE_WIDTH) area = Area.OBSTACLE1;
        else if (x < FIELD_LENGTH - ALLIANCE_WIDTH - OBSTACLE_WIDTH) area = Area.NETURAL;
        else if (x < FIELD_LENGTH - ALLIANCE_WIDTH) area = Area.OBSTACLE2;
        else area = Area.OTHER_ALLIANCE;

        hubDistance = pose.getTranslation().getDistance(HUB);
        hubRotation = HUB.minus(pose.getTranslation()).getAngle();
        hubHeading = hubRotation.getDegrees();
    }

    private static void setRed(boolean red) {
        isRed = red;
        HUB = red ? RED_HUB : BLUE_HUB;
    }

    public static boolean getIsRed() {
        return isRed;
    }

    @Override
    public void initSendable(SendableBuilder builder) {
        builder.addDoubleProperty("Match Time", () -> matchTime, null);
        builder.addStringProperty("Shift", () -> shift.toString(), null);
        builder.addDoubleProperty("Shift Time", () -> singeltimer, null);
        builder.addStringProperty("Area", () -> area.toString(), null);
        builder.addDoubleProperty("Hub Distance", () -> hubDistance, null);
        builder.addDoubleProperty("Hub Heading", () -> hubHeading, null);
        builder.addBooleanProperty("Is Red", () -> isRed, null); // read-only: the alliance actually in use

        SendableChooser<AllianceChoice> allianceChooser = new SendableChooser<>();
        allianceChooser.setDefaultOption("AUTO", AllianceChoice.AUTO);
        allianceChooser.addOption("RED", AllianceChoice.RED);
        allianceChooser.addOption("BLUE", AllianceChoice.BLUE);
        allianceChooser.onChange(c -> allianceChoice = c);
        SmartDashboard.putData("Alliance", allianceChooser);
        builder.addStringProperty("State", () -> state.toString(), null);
        

        SendableChooser<CastomState> stateChooser = new SendableChooser<>();

        for (CastomState s : CastomState.values()) {
            if (s == CastomState.NONE) stateChooser.setDefaultOption(s.toString(), s);
            else stateChooser.addOption(s.toString(), s);
        }

        stateChooser.onChange(s -> castomState = s);
        SmartDashboard.putData("CustomState", stateChooser);
    }
}