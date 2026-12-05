package org.firstinspires.ftc.teamcode;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;

public class Poses {
    /*
    All poses are defined as if we are on the RED alliance. When we are on the BLUE alliance,
    it's as if all of these positions are rotated 180° about the center of the field.

                FAR FROM GARDEN
    ---------------------------------------
    | (0, 141.5)           (141.5, 141.5) |
    |                                     |
    |           (70.75, 70.75)            |
    |                                     |
    | (0, 0)                   (141.5, 0) |
    ---------------------------------------
                  NEAR GARDEN
     */

    private static final PoseFactory poseFactory = PoseFactory.degrees();
    public static final Pose nearGardenPark = poseFactory.of(12, 96, 90);

    public static Pose start = poseFactory.of(55, 9, 90);

    public static Pose startRedAudience = poseFactory.of(84, 136, 270);
    public static Pose startBlueAudience = poseFactory.of(60, 136, 270);
    public static Pose startRedScoring = poseFactory.of(84, 8, 90);
    public static Pose startBlueScoring = poseFactory.of(60, 8, 90);



    public static Pose shootPoint = poseFactory.of(55, 30, 90);
    public static Pose collectStartPoint = poseFactory.of(9, 29, 270);
    public static Pose collectEndPoint = poseFactory.of(9, 12, 270);
    public static Pose parkPointStart = poseFactory.of(9, 70, 90);
    public static Pose parkPointEnd = poseFactory.of(9, 90, 90);

}
