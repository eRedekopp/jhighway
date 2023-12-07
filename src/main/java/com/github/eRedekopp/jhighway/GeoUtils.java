package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;

import java.util.Arrays;

public class GeoUtils {

    public static final double ONE_DEGREE_LON_AT_EQUATOR_KMS = 111.321;

    public static double kmsToDegrees(double kms, Coordinate[] points) {
        return kms / getWidthOfDegreeLatitudeOnPath(points);
    }

    public static double getWidthOfDegreeLatitudeOnPath(Coordinate[] points) {
        double widestLat = Arrays.stream(points).parallel().mapToDouble(p -> Math.abs(p.y)).min().orElseThrow();
        return Math.cos(Math.toRadians(widestLat)) * ONE_DEGREE_LON_AT_EQUATOR_KMS;
    }
}
