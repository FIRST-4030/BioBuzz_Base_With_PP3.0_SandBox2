package org.firstinspires.ftc.teamcode;

import androidx.annotation.NonNull;

import com.qualcomm.robotcore.hardware.Gamepad;
import org.firstinspires.ftc.robotcore.external.Telemetry;

public class AllianceStorage {
    public enum Alliance {
        RED,
        BLUE,
        UNKNOWN,
    }
    private static Alliance alliance = Alliance.UNKNOWN;

    @NonNull
    public static Alliance getAlliance() {
        if (alliance == null) return Alliance.UNKNOWN;
        return alliance;
    }

    public static void setAlliance(Alliance alliance) {
        AllianceStorage.alliance = alliance;
    }

    /**
     * Prints information about Blackboard values and lets the user adjust them manually if need be.
     * @param telemetry The telemetry instance to print to.
     * @param gamepad The gamepad that should be used to adjust values.
     */
    public static void initLoopProcess(Telemetry telemetry, Gamepad gamepad) {

        telemetry.addData("Alliance", AllianceStorage.getAlliance());
        telemetry.addLine("^^^ LB : Blue,  RB : Red ^^^");
        telemetry.addLine();

        if (gamepad.leftBumperWasReleased()) {
                AllianceStorage.setAlliance(Alliance.BLUE);
            }
        else if (gamepad.rightBumperWasReleased()) {
                AllianceStorage.setAlliance(Alliance.RED);
            }

    }
}
