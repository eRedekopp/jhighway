package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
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
                    new LocationAlongPath(-1, 0, null, pointDistance + dist),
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

    public double kmsToDegreesAlongPath(double kms) {
        double totalKms = this.lengthMeters / 1000;
        double travelDistancePropOfRoute = Double.min(1, kms / totalKms);
        return travelDistancePropOfRoute * (this.path.getEndIndex() - this.path.getStartIndex());
    }

    public double degreesAlongPathToKms(double degs) {
        double totalKms = this.lengthMeters / 1000;
        double travelDistancePropOfRoute = Double.min(1, degs / (this.path.getEndIndex() - this.path.getStartIndex()));
        return travelDistancePropOfRoute * totalKms;
    }

    public List<LocationAlongPath> getLocationsSortedByDistance() {
        return Arrays.asList(this.locationsSortedByDistance);
    }

    public Coordinate[] getPathPointsAfter(double lat, double lon) {
        double idx = this.path.indexOf(new Coordinate(lon, lat));
        Geometry subline = this.path.extractLine(idx, this.path.getEndIndex());
        return subline.getCoordinates();
    }

    public Coordinate[] getPathPointsBetween(double startLat, double startLon, double endLat, double endLon) {
        double startIdx = this.path.indexOf(new Coordinate(startLon, startLat));
        double stopIdx = this.path.indexOf(new Coordinate(endLon, endLat));
        Geometry subline = this.path.extractLine(startIdx, stopIdx);
        return subline.getCoordinates();
    }

    public Coordinate getPointAtOffset(double distKms) {
        return this.path.extractPoint(distKms);
    }

    public Coordinate getPointAtOffsetFrom(double lat, double lon, double distKms) {
        double dist = this.kmsToDegreesAlongPath(distKms);
        Coordinate start = new Coordinate(lon, lat);
        double startDist = this.path.indexOf(start);
        return this.path.extractPoint(startDist + dist);
    }

    public double getDistanceBetween(double fromLat, double fromLon, double toLat, double toLon) {
        Coordinate from = new Coordinate(fromLon, fromLat);
        Coordinate to = new Coordinate(toLon, toLat);
        double distDegs = this.path.indexOf(to) - this.path.indexOf(from);
        return this.degreesAlongPathToKms(distDegs);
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
