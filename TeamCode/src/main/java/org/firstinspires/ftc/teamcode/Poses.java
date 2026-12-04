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
}
