package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.linearref.LengthIndexedLine;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class RoutePlanningData {

    private final LocationAlongPath[] locationsSortedByDistance;

    private final LengthIndexedLine path;

    private final double lengthMeters;


    public RoutePlanningData(
            LocationAlongPath[] locationsSortedByDistance,
            LengthIndexedLine path,
            double lengthMeters
    ) {
        this.locationsSortedByDistance = locationsSortedByDistance;
        this.path = path;
        this.lengthMeters = lengthMeters;
    }

    public List<LocationAlongPath> getLocationsAfterPoint(double lat, double lon) {
        return this.getLocationsWithinLengthFromPoint(lat, lon, Double.POSITIVE_INFINITY);
    }

    public List<LocationAlongPath> getLocationsWithinLengthFromPoint(double lat, double lon, double distKms) {
        double dist = this.kmsToDegreesAlongPath(distKms);
        Coordinate point = new Coordinate(lon, lat);
        double pointDistance = this.path.indexOf(point);
        // Find the first idx after lat,lon
        int startIdx = Arrays.binarySearch(
                this.locationsSortedByDistance,
                new LocationAlongPath(-1, 0, point, pointDistance),
                Comparator.comparingDouble(l-> l.pathOffset)
        );
        if (startIdx < 0) startIdx = -1 * startIdx - 1;
        while (startIdx > 0 && this.locationsSortedByDistance[startIdx-1].pathOffset >= pointDistance) startIdx--;

        // Find the first index after lat,lon + dist
        int stopIdx = this.locationsSortedByDistance.length;
        if (this.path.getEndIndex() > dist + pointDistance) {
            stopIdx = Arrays.binarySearch(
                    this.locationsSortedByDistance,
                    new LocationAlongPath(-1, 0, point, pointDistance + dist),
                    Comparator.comparingDouble(l -> l.pathOffset)
            );
            if (stopIdx < 0) stopIdx = -1 * stopIdx - 1;
            while (
                    stopIdx < this.locationsSortedByDistance.length - 1
                            && this.locationsSortedByDistance[stopIdx].pathOffset <= pointDistance
            ) stopIdx++;
        }

        return Arrays.asList(Arrays.copyOfRange(this.locationsSortedByDistance, startIdx, stopIdx));
    }

    private double kmsToDegreesAlongPath(double kms) {
        double totalKms = this.lengthMeters / 1000;
        double travelDistancePropOfRoute = Double.min(1, kms / totalKms);
        return travelDistancePropOfRoute * (this.path.getEndIndex() - this.path.getStartIndex());
    }

    public List<LocationAlongPath> getLocationsSortedByDistance() {
        return Arrays.asList(this.locationsSortedByDistance);
    }

    public LengthIndexedLine getPath() {
        return this.path;
    }

    public List<Coordinate> getPathPoints() {
        return Arrays.asList(
                this.path.extractLine(
                        this.path.getStartIndex(),
                        this.path.getEndIndex()
                ).getCoordinates()
        );
    }
}
