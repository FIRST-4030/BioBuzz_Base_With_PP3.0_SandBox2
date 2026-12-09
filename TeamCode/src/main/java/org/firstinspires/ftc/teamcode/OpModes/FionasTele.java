/* Copyright (c) 2017 FIRST. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted (subject to the limitations in the disclaimer below) provided that
 * the following conditions are met:
 *
 * Redistributions of source code must retain the above copyright notice, this list
 * of conditions and the following disclaimer.
 *
 * Redistributions in binary form must reproduce the above copyright notice, this
 * list of conditions and the following disclaimer in the documentation and/or
 * other materials provided with the distribution.
 *
 * Neither the name of FIRST nor the names of its contributors may be used to endorse or
 * promote products derived from this software without specific prior written permission.
 *
 * NO EXPRESS OR IMPLIED LICENSES TO ANY PARTY'S PATENT RIGHTS ARE GRANTED BY THIS
 * LICENSE. THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO,
 * THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package org.firstinspires.ftc.teamcode.OpModes;

import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.commands.Commands.infinite;


import static org.firstinspires.ftc.teamcode.Poses.start;
import static org.firstinspires.ftc.teamcode.Poses.startBlueAudience;
import static org.firstinspires.ftc.teamcode.Poses.startBlueScoring;
import static org.firstinspires.ftc.teamcode.Poses.startRedAudience;
import static org.firstinspires.ftc.teamcode.Poses.startRedScoring;

import android.annotation.SuppressLint;

import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.IMU;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.YawPitchRollAngles;
import org.firstinspires.ftc.teamcode.AllianceStorage;
import org.firstinspires.ftc.teamcode.Blackboard;
import org.firstinspires.ftc.teamcode.Chassis;
import org.firstinspires.ftc.teamcode.Limelight;
import org.firstinspires.ftc.teamcode.UtilOpModes.ControlHub;

import java.util.List;

/*
 * This file contains an example of an iterative (Non-Linear) "OpMode".
 * An OpMode is a 'program' that runs in either the autonomous or the teleop period of an FTC match.
 * The names of OpModes appear on the menu of the FTC Driver Station.
 * When a selection is made from the menu, the corresponding OpMode
 * class is instantiated on the Robot Controller and executed.
 *
 * This particular OpMode just executes a basic Tank Drive Teleop for a two wheeled robot
 * It includes all the skeletal structure that all iterative OpModes contain.
 *
 * Use Android Studio to Copy this Class, and Paste it into your team's code folder with a new name.
 * Remove or comment out the @Disabled line to add this OpMode to the Driver Station OpMode list
 */

@TeleOp(name="FionasTele")

public class FionasTele extends OpMode
{
    // Declare OpMode members.
    public IMU imu;
    public Chassis chassis;
    public Limelight limelight;
    private ElapsedTime runtime = new ElapsedTime();
    private DcMotor shooter;
    private ControlHub controlHub;
    private Follower follower;
    private double shootSpeed =.2;
    private double collectSpeed = -0.2;
    private Limelight.HiveCell currentHiveCell;
    private Pose starterPose;


    /*
     * Code to run ONCE when the driver hits INIT
     */
    @Override
    public void init() {
        shooter = hardwareMap.get(DcMotor .class, "shooter");
        controlHub = new ControlHub(hardwareMap);
        imu = hardwareMap.get(IMU.class, "imu");
        chassis = new Chassis(hardwareMap);
        limelight = new Limelight(hardwareMap);
        follower = controlHub.createRobotSpecificFollower();


        Scheduler.reset();
        schedule(
                limelight.periodic(),
                infinite(follower::update)

        );

    }

    /*
     * Code to run REPEATEDLY after the driver hits INIT, but before they hit START
     */
    @Override
    public void init_loop() {
        controlHub.processBotIdentificationTelemetry(telemetry);
        telemetry.addLine("Press Y for Blue Audience");
        telemetry.addLine("Press B for Red Audience");
        telemetry.addLine("Press A for Red  Scoring");
        telemetry.addLine("Press X for Blue Scoring");
        if(gamepad1.yWasReleased())
        {
            limelight.setPipeline(Limelight.BLUE_AUDIENCE_PIPELINE);
            currentHiveCell = Limelight.HiveCell.BLUE_AUDIENCE;
            starterPose = startBlueAudience;
        }
        if(gamepad1.bWasReleased())
        {
            limelight.setPipeline(Limelight.RED_AUDIENCE_PIPELINE);
            currentHiveCell = Limelight.HiveCell.RED_AUDIENCE;
            starterPose = startRedAudience;
        }
        if(gamepad1.aWasReleased())
        {
            limelight.setPipeline(Limelight.RED_SCORING_PIPELINE);
            currentHiveCell = Limelight.HiveCell.RED_SCORING;
            starterPose = startRedScoring;
        }
        if(gamepad1.xWasReleased())
        {
            limelight.setPipeline(Limelight.BLUE_SCORING_PIPELINE);
            currentHiveCell = Limelight.HiveCell.BLUE_SCORING;
            starterPose = startBlueScoring;
        }
        limelight.getTagLocations(currentHiveCell, imu);
        AllianceStorage.initLoopProcess(telemetry,gamepad1);
//        telemetry.addData("Current Pipeline:", limelight.getCurrentPipelineName());
        telemetry.update();
        Scheduler.execute();

       // Blackboard.initLoopProcess(telemetry, gamepad1);


    }


    @Override
    public void start() {
        follower.setPose(starterPose);


    }

    /*
     * Code to run REPEATEDLY after the driver hits START but before they hit STOP
     */
    @SuppressLint("DefaultLocale")
    @Override
    public void loop() {
        handleControls();
        arcadeDrive(gamepad1);
        telemetry.addData("PipeLine name:", limelight.getCurrentPipelineName());
        telemetry.addData("Can see tags:", limelight.canSeeHiveCell(currentHiveCell));


        Pose pose = follower.pose();
        telemetry.addLine(String.format("X: %5.2f, Y: %5.2f, Heading: %5.2f", pose.x(), pose.y(), Math.toDegrees(pose.heading())));
        telemetry.update();
      //  Pose limelightPose = limelight.();
      //  follower.setPose(limelightPose);
        Scheduler.execute();
    }

    /*
     * Code to run ONCE after the driver hits STOP
     */
    @Override
    public void stop() {
    }

    public void arcadeDrive(Gamepad gamepad) {
        ManualDrive.driveOrHold(follower,
                -gamepad.left_stick_y, -gamepad.left_stick_x, -gamepad.right_stick_x);
    }

    public void handleControls()
    {
        //else if statement used to prevent inteference with other functions
        //shooter
        if(gamepad1.rightTriggerWasPressed() ) {
            shooter.setPower(shootSpeed);
        } else if (gamepad1.rightTriggerWasReleased()) {
            shooter.setPower(0);
        }
        //eject shooter
        if(gamepad1.rightBumperWasPressed() ) {
            shooter.setPower(-shootSpeed);
        } else if (gamepad1.rightBumperWasReleased()) {
            shooter.setPower(0);
        }

        //collector
        if(gamepad1.leftTriggerWasPressed() ) {
            shooter.setPower(collectSpeed);
        } else if (gamepad1.leftTriggerWasReleased()) {
            shooter.setPower(0);
        }
        //eject collector
        if(gamepad1.leftBumperWasPressed() ) {
            shooter.setPower(-collectSpeed);
        } else if (gamepad1.leftBumperWasReleased()) {
            shooter.setPower(0);
        }


        //go to park


    }

}
