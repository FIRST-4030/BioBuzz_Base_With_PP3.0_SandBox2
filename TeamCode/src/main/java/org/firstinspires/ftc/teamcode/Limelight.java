package org.firstinspires.ftc.teamcode;

import static com.pedropathing.ivy.commands.Commands.infinite;


import android.annotation.SuppressLint;

import com.pedropathing.ivy.Command;
import com.qualcomm.hardware.bosch.BNO055IMU;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.LLStatus;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;

import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;

import java.util.ArrayList;
import java.util.List;

public class Limelight {

    public Limelight3A limelight3A;
    // Use internal results and status so we can update the data once each loop and use those
    // same results throughout the loop.
    // Be careful: changing values on the limelight won't result in a readable change until
    // the next loop at the earliest.
    private LLResult internalLatestResult;
    private LLStatus internalLatestStatus;

    public enum HiveCell {
        RED_SCORING,
        RED_AUDIENCE,
        BLUE_SCORING,
        BLUE_AUDIENCE,
        NONE,
    }

    // Pipeline ID constants
    public static final int RED_BOTH_PIPELINE = 0;
    public static final int BLUE_BOTH_PIPELINE = 1;

    public static final int RED_SCORING_PIPELINE = 2;
    public static final int RED_AUDIENCE_PIPELINE = 3;

    public static final int BLUE_AUDIENCE_PIPELINE = 4;
    public static final int BLUE_SCORING_PIPELINE = 5;

    public static final int POLLEN_PIPELINE = 6;
    public static final int ALL_HIVES_PIPELINE = 7; // TODO: Make this!!!!!!!!!!!!!!

    // Thresholds for aiming
    private static final double X_ERROR_THRESHOLD = 8;
    private static final double Y_ERROR_THRESHOLD = 8;

    private boolean isTagVisible;
    private boolean isTagInRange;

    private double ty, tx, goalYaw, goalRange, target_height, camera_height, camera_angle;
    private boolean isDataCurrent;
    private final double METERS_TO_INCHES =39.3701;
    private double currentY, currentX, currentYaw;



    // Used so that we only switch pipelines once the last requested pipeline has been successfully
    // switched to
    private int lastRequestedPipeline = -1;
    private final ElapsedTime timeSinceLastPipelineSwitch = new ElapsedTime();
    private Telemetry telemetry;
    public Limelight(HardwareMap hardwareMap, Telemetry telemetry) {
        this.telemetry = telemetry;
        limelight3A = hardwareMap.get(Limelight3A.class, "limelight");
        limelight3A.setPollRateHz(100); // This sets how often we ask Limelight for data (100 times per second)
        limelight3A.start(); // This tells Limelight to start looking!
    }

    public void updateData() {
        internalLatestResult = limelight3A.getLatestResult();
        internalLatestStatus = limelight3A.getStatus();
    }

    public HiveCell getHiveCellFromTagID(int tagID) {
        switch (tagID) {
            case 30:
            case 31:
            case 32:
            case 33:
                return HiveCell.RED_SCORING;
            case 34:
            case 35:
            case 36:
            case 37:
                return HiveCell.RED_AUDIENCE;
            case 38:
            case 39:
            case 40:
            case 41:
                return HiveCell.BLUE_AUDIENCE;
            case 42:
            case 43:
            case 44:
            case 45:
                return HiveCell.BLUE_SCORING;
            default:
                return HiveCell.NONE;
        }
    }

    public String getCurrentPipelineName() {
        switch (getCurrentPipelineID()) {
            case RED_BOTH_PIPELINE:
                return "RED HIVE";
            case BLUE_BOTH_PIPELINE:
                return "BLUE HIVE";
            case POLLEN_PIPELINE:
                return "POLLEN";
            case RED_AUDIENCE_PIPELINE:
                return "RED AUDIENCE";
            case RED_SCORING_PIPELINE:
                return "RED SCORING";
            case BLUE_AUDIENCE_PIPELINE:
                return "BLUE AUDIENCE";
            case BLUE_SCORING_PIPELINE:
                return "BLUE SCORING";
            case ALL_HIVES_PIPELINE:
                return "ALL HIVES";
            default:
                return "Unnamed pipeline";
        }
    }

    public AllianceStorage.Alliance getAllianceOfPipeline(int pipelineId) {
        switch (pipelineId) {
            case RED_BOTH_PIPELINE:
                return AllianceStorage.Alliance.RED;
            case BLUE_BOTH_PIPELINE:
                return AllianceStorage.Alliance.BLUE;
            default:
                return AllianceStorage.Alliance.UNKNOWN;
        }
    }

    public boolean limelightPipelineIsCurrent() {
        if (getCurrentPipelineID() == -1) return false;
        if (lastRequestedPipeline == -1) return true;
        // If 1.0 second has passed since the switch request, treat it as timed out to allow retry
        if (timeSinceLastPipelineSwitch.seconds() > 1.0) return true;
        return lastRequestedPipeline == getCurrentPipelineID();
    }

    public void switchToPollenCollectingPipeline() {
        setPipeline(POLLEN_PIPELINE);
    }

    public void switchToAllianceHivePipeline() {
        switch (AllianceStorage.getAlliance()) {
            case RED:
                setPipeline(RED_BOTH_PIPELINE);
                break;
            case BLUE:
                setPipeline(BLUE_BOTH_PIPELINE);
                break;
            default:
                setPipeline(ALL_HIVES_PIPELINE);
        }
    }

    public void switchToExactHivePipeline() {
        switch (AllianceStorage.getAlliance()) {
            case RED:
                if (BotposeStorage.botpose.y() > 70.5) {
                    setPipeline(RED_SCORING_PIPELINE);
                } else {
                    setPipeline(RED_AUDIENCE_PIPELINE);
                }
                break;
            case BLUE:
                if (BotposeStorage.botpose.y() > 70.5) {
                    setPipeline(BLUE_AUDIENCE_PIPELINE);
                } else {
                    setPipeline(BLUE_SCORING_PIPELINE);
                }
                break;
            default:
                setPipeline(ALL_HIVES_PIPELINE);
        }
    }

    public void switchToAllHivesPipeline() {
        setPipeline(ALL_HIVES_PIPELINE);
    }

    public boolean canSeeHiveCell(HiveCell hiveCell) {
        boolean canSeeHiveCell = false;

        if (!latestStatusIsValid()) {
            return false;
        }

        List<LLResultTypes.FiducialResult> fiducials = internalLatestResult.getFiducialResults();
        if (fiducials == null) return false;

        for (LLResultTypes.FiducialResult fiducial : fiducials) {
            if (getHiveCellFromTagID(fiducial.getFiducialId()) == hiveCell) {
                canSeeHiveCell = true;
                break;
            }
        }

        return canSeeHiveCell;
    }

    public List<Integer> getTagIDsFromFiducials(List<LLResultTypes.FiducialResult> fiducials) {
        List<Integer> visibleTagIDs = new ArrayList<>();
        for (LLResultTypes.FiducialResult fiducial : fiducials) {
            visibleTagIDs.add(fiducial.getFiducialId());
        }

        return visibleTagIDs;
    }

    public boolean resultHasGoodTargets() {
        return (internalLatestResult != null && internalLatestResult.isValid());
    }

    public boolean latestStatusIsValid() {
        return (internalLatestStatus != null);
    }

    public int getCurrentPipelineID() {
        if (!latestStatusIsValid()) return -1;
        return internalLatestStatus.getPipelineIndex();
    }

    public boolean isOnTarget() {
        if (resultHasGoodTargets()) {
            return (Math.abs(internalLatestResult.getTx()) < X_ERROR_THRESHOLD &&
                    Math.abs(internalLatestResult.getTy()) < Y_ERROR_THRESHOLD
//                    internalLatestResult.getTa() > 0.01 // TODO: TUNE THIS FOR DISTANCE CHECKING FOR AIMING!!!!
            );
        } else {
            return false;
        }
    }

    public double getDistanceCMFromHive() {
        if (!resultHasGoodTargets()) return 0;
        return (-16.48877 * getTa()) + 155.21188;
    }

    public double getTa() {
        if (resultHasGoodTargets()) {
            return internalLatestResult.getTa();
        } else {
            return 0;
        }
    }

    public double getXError() {
        if (resultHasGoodTargets()) {
            return internalLatestResult.getTx();
        } else {
            return 0;
        }
    }

    public double getYError() {
        if (resultHasGoodTargets()) {
            return internalLatestResult.getTy();
        } else {
            return 0;
        }
    }

    public void setPipeline(int pipelineID) {
        lastRequestedPipeline = pipelineID;

        if (!limelightPipelineIsCurrent()) return;
        timeSinceLastPipelineSwitch.reset();

        if (getCurrentPipelineID() == pipelineID) return;

        limelight3A.pipelineSwitch(pipelineID);
    }

    public ElapsedTime getTimeSinceLastPipelineSwitch() {
        return timeSinceLastPipelineSwitch;
    }

    public LLResult getLatestResult() {
        return internalLatestResult;
    }

    // --- Ivy ---

    public Command periodic() {
        return infinite(this::updateData);
    }

    public void getTagLocations(HiveCell current, IMU imu) {
        LLResult result;
        YawPitchRollAngles orientation;

        int leftID;
        int rightID;
        if (current == HiveCell.RED_SCORING) {
            leftID = 30;
            rightID = 33;

        } else if (current == HiveCell.RED_AUDIENCE) {
            leftID = 34;
            rightID = 37;

        } else if (current == HiveCell.BLUE_SCORING) {
            leftID = 38;
            rightID = 41;

        } else if (current == HiveCell.BLUE_AUDIENCE) {
            leftID = 44;
            rightID = 37;

        }



//        if (current.equals("Left")) {
//            limelight3A.pipelineSwitch(1);
//
//            orientation = imu.getRobotYawPitchRollAngles();
//            limelight3A.updateRobotOrientation(orientation.getYaw());
//
//            result = limelight3A.getLatestResult();
//            List<LLResultTypes.FiducialResult> fiducials = result.getFiducialResults();
//
//            for (LLResultTypes.FiducialResult fiducial : fiducials) {
//                int tagId = fiducial.getFiducialId();
//                if (tagId == 24) {
//                    Pose3D botposeRedMT2 = result.getBotpose_MT2();
//                    redSideXMT2 = botposeRedMT2.getPosition().x;
//                    redSideYMT2 = botposeRedMT2.getPosition().y;
//                    Pose3D botposeRed = result.getBotpose();
//                    redSideX = botposeRed.getPosition().x;
//                    redSideY = botposeRed.getPosition().y;
////                    telemetry.addLine(String.format("Red: xMT2=%6.2f, yMT2=%6.2f",redSideXMT2,redSideYMT2));
////                    telemetry.addLine(String.format("     x=%6.2f, y=%6.2f",redSideX,redSideY));
//                }
//            }
//        }
//
//        if (color.equals("Right")) {
//            limelight3A.pipelineSwitch(5);
//
//            orientation = imu.getRobotYawPitchRollAngles();
//            limelight3A.updateRobotOrientation(orientation.getYaw());
//
//            result = limelight3A.getLatestResult();
//            List<LLResultTypes.FiducialResult> fiducials = result.getFiducialResults();
//
//            for (LLResultTypes.FiducialResult fiducial : fiducials) {
//                int tagId = fiducial.getFiducialId();
//                if (tagId == 20) {
//                    Pose3D botposeBlueMT2 = result.getBotpose_MT2();
//                    blueSideXMT2 = botposeBlueMT2.getPosition().x;
//                    blueSideYMT2 = botposeBlueMT2.getPosition().y;
//                    Pose3D botposeBlue = result.getBotpose();
//                    blueSideX = botposeBlue.getPosition().x;
//                    blueSideY = botposeBlue.getPosition().y;
////                    telemetry.addLine(String.format("Blue: xMT2=%6.2f, yMT2=%6.2f",blueSideXMT2,blueSideYMT2));
////                    telemetry.addLine(String.format("      x=%6.2f, y=%6.2f",blueSideX,blueSideY));
//                }
//            }
//        }
    }

    public double makeInchesAndPedro(double meters)
    {
        return meters*39.3701 +72;
    }
    public double makeInches(double meters)
    {
        return meters*39.3701;
    }

    @SuppressLint("DefaultLocale")
    public void process()
    {
        LLResult result = limelight3A.getLatestResult();
        telemetry.addData("Valid:", result.isValid());
        if(result.isValid())
        {

//            telemetry.addData("MT2 X (ft)", "%.3f", currentX);
//            telemetry.addData("MT2 Y (ft)", "%.3f", currentY);
//            telemetry.addData("MT2 Yaw (deg)", "%.1f", currentYaw);
//            telemetry.addData("Fidusial", result.getFiducialResults());
//            telemetry.addData("git ty", result.getTy());
//            telemetry.addData("getty tx", result.getTx());
//            telemetry.addData("gitty ta", result.getTa());

            telemetry.addLine(String.format("X: %5.2f, Y: %5.2f, Heading: %5.2f", makeInches(result.getBotpose_MT2().getPosition().x), makeInches(result.getBotpose_MT2().getPosition().y), makeInches(result.getBotpose_MT2().getPosition().z)));
            List<LLResultTypes.FiducialResult> tags = result.getFiducialResults();

            for(LLResultTypes.FiducialResult tag : tags)
            {
               // telemetry.addLine(String.format("X: %5.2f, Y: %5.2f, Heading: %5.2f", makeInchesAndPedro(tag.getRobotPoseFieldSpace().getPosition().x), makeInchesAndPedro(tag.getRobotPoseFieldSpace().getPosition().y), makeInchesAndPedro(tag.getRobotPoseFieldSpace().getPosition().z)));
//                telemetry.addData("git fid ID", tag.getFiducialId());
//                telemetry.addData("getty camera", tag.getCameraPoseTargetSpace());
//                telemetry.addData("gitty area", tag.getTargetArea());

            }
        }

    }

//    public boolean process() {
//
//
//        LLResult result = limelight3A.getLatestResult();
//        if (result != null && result.isValid()) {
//            Pose3D botPoseMT2 = result.getBotpose_MT2();
//
//            if (botPoseMT2 != null) {
//                currentX = botPoseMT2.getPosition().x * METERS_TO_INCHES; // Feet from field center
//                currentY = botPoseMT2.getPosition().y * METERS_TO_INCHES; // Feet from field center
//                currentYaw = botPoseMT2.getOrientation().getYaw(BNO055IMU.AngleUnit.DEGREES.toAngleUnit());
//
//                telemetry.addData("MT2 X (ft)", "%.3f", currentX);
//                telemetry.addData("MT2 Y (ft)", "%.3f", currentY);
//                telemetry.addData("MT2 Yaw (deg)", "%.1f", currentYaw);
//                telemetry.addData("Fidusial", result.getFiducialResults());
//                telemetry.addData("git ty", result.getTy());
//                telemetry.addData("getty tx", result.getTx());
//                telemetry.addData("gitty ta", result.getTa());
//
//
//            } else {
//                telemetry.addData("Status", "No AprilTag Detected");
//            }
//            return true;
//        } else {
//            return false;
//        }
//    }
//}


//            LLResult result = limelight3A.getLatestResult();
//            if (result != null && result.isValid()) {
//                Pose3D botPose = result.getBotpose();
//
//                tx = result.getTx(); // How far left or right the target is (degrees)
//                ty = result.getTy(); // How far up or down the target is (degrees)
//
//                double ta = result.getTa(); // How big the target looks (0%-100% of the image)
//                if (botPose != null) {
//
//                    goalYaw = botPose.getOrientation().getYaw();
//                    goalRange = (target_height - camera_height) / (Math.tan(Math.toRadians(ty) + camera_angle));
//
//                    isDataCurrent = true;
//                } else {
//                    isDataCurrent = false;
//                }
//
////            telemetry.addData("pipeline", result.getPipelineIndex());
////            telemetry.addData("limelight Range", goalRange);
//            } else {
//                isDataCurrent = false;
////            telemetry.addData("Limelight", "No Targets");
//            }
//            return isDataCurrent;
        }


