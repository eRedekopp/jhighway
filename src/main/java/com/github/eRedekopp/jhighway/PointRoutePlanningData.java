package com.github.eRedekopp.jhighway;

import org.locationtech.jts.algorithm.distance.PointPairDistance;
import org.locationtech.jts.geom.Coordinate;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class PointRoutePlanningData extends RoutePlanningData {

    private Coordinate point;

    public PointRoutePlanningData(List<Location> locations, Coordinate point) {
        super(locations, new Coordinate[]{point});
        this.point = point;
    }

    protected void initializePoints(Coordinate[] points) {
        if (points.length != 1)
            throw new IllegalArgumentException("PointRoutePlanningData got != 1 points: " + points.length);
        this.point = points[0];
    }

    @Override
    public Coordinate getStartPoint() {
        return this.point;
    }

    @Override
    public Coordinate getEndPoint() {
        return this.point;
    }

    @Override
    protected LocationAlongPath[] sortByDistance(List<Location> locations) {
        return locations.parallelStream()
                .map(l -> l.alongPath(this.getDistanceToPoint(l.point)))
                .sorted(Comparator.comparingDouble(l -> l.pathOffset))
                .toArray(LocationAlongPath[]::new);
    }

    private double getDistanceToPoint(Coordinate other) {
        PointPairDistance p = new PointPairDistance();
        p.initialize(this.point, other);
        return p.getDistance();
    }

    @Override
    public List<LocationAlongPath> getLocationsWithinLengthFromPoint(double lat, double lon, double distKms) {
        if (distKms < 0) throw new IllegalArgumentException("Negative distance: " + distKms);
        return this.getLocationsSortedByDistance();
    }

    @Override
    public Coordinate[] getPathPointsAfter(double lat, double lon) {
        return new Coordinate[]{this.point};
    }

    @Override
    public Coordinate[] getPathPointsBetween(double startLat, double startLon, double endLat, double endLon) {
        return new Coordinate[]{this.point};
    }

    @Override
    public Coordinate getPointAtOffsetFrom(double lat, double lon, double distKms) {
        if (distKms < 0) throw new IllegalArgumentException("Negative distance: " + distKms);
        return this.point;
    }

    @Override
    public double getKilometersBetween(double fromLat, double fromLon, double toLat, double toLon) {
        return 0;
    }

    @Override
    public double getTotalDistanceKms() {
        return 0;
    }

    @Override
    public List<Coordinate> getPathPoints() {
        return List.of(this.point);
    }

    @Override
    public double kmsToDegreesAlongPath(double kms) {
        return GeoUtils.kmsToDegrees(kms, new Coordinate[]{this.point});
    }

    @Override
    public double degreesAlongPathToKms(double degs) {
        return GeoUtils.degreesToKms(degs, new Coordinate[]{this.point});
    }
}
