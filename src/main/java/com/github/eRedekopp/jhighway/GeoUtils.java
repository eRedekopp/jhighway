package com.github.eRedekopp.jhighway;

import com.graphhopper.reader.osm.Pair;
import org.locationtech.jts.geom.Coordinate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class GeoUtils {

    public static final double ONE_DEGREE_LON_AT_EQUATOR_KMS = 111.321;

    public static final double EARTH_RADIUS_KMS = 6371.0;

    public static final double EARTH_CIRCUMFERENCE_KMS = 2 * Math.PI * EARTH_RADIUS_KMS;

    public static double kmsToDegrees(double kms, Coordinate[] points) {
        return kms / getWidthOfDegreeLatitudeOnPath(points);
    }

    public static double degreesToKms(double degs, Coordinate[] points) {
        return degs * getWidthOfDegreeLatitudeOnPath(points);
    }

    public static double getWidthOfDegreeLatitudeOnPath(Coordinate[] points) {
        if (points.length == 0) throw new IllegalArgumentException("Empty array");

        double avgLat;
        if (points.length == 1) {
            avgLat = points[0].y;
        }
        else {
            List<Pair<Coordinate, Coordinate>> legs = new ArrayList<>(points.length);
            for (int i = 1; i < points.length; i++) legs.add(new Pair<>(points[i-1], points[i]));

            AtomicReference<Double> totalLen = new AtomicReference<>(0.0);
            avgLat = legs.stream()
                    .parallel()
                    .mapToDouble(p -> {
                        double len = Math.sqrt(
                                Math.pow(p.first.x - p.second.x, 2) + Math.pow(p.first.y - p.second.y, 2)
                        );
                        double avg = Math.abs(p.first.y - p.second.y) / 2;
                        totalLen.accumulateAndGet(len, Double::sum);
                        return len * avg;
                    })
                    .sum();
            avgLat /= totalLen.get();
        }

        return Math.cos(Math.toRadians(avgLat)) * ONE_DEGREE_LON_AT_EQUATOR_KMS;
    }

    public static double haversineLengthKms(Coordinate[] coords) {
        if (coords.length == 0) throw new IllegalArgumentException("Empty array");

        double length = 0;
        Coordinate curLocation = coords[0];

        for (int i = 1; i < coords.length; i++) {
            Coordinate nextLocation = coords[i];
            double latDistance = Math.toRadians(curLocation.y - nextLocation.y);
            double lonDistance = Math.toRadians(curLocation.x - nextLocation.x);
            double a = Math.pow(Math.sin(latDistance / 2), 2)
                    + Math.cos(Math.toRadians(curLocation.y))
                    * Math.cos(Math.toRadians(nextLocation.y))
                    * Math.pow(Math.sin(lonDistance / 2), 2);
            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
            length += EARTH_RADIUS_KMS * c;
            curLocation = nextLocation;
        }
        return length;
    }
}
