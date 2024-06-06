package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.linearref.LengthIndexedLine;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class PathRoutePlanningData extends RoutePlanningData {

    private LengthIndexedLine path;

    private final double lengthMeters;

    public PathRoutePlanningData(
             List<Location> locations,
             Coordinate[] points,
             double lengthMeters
    ) {
        super(locations, points);
        this.lengthMeters = lengthMeters;
    }

    protected void initializePoints(Coordinate[] points) {
        this.path = new LengthIndexedLine(new GeometryFactory().createLineString(points));
    }

    @Override
    public Coordinate getStartPoint() {
        return this.path.extractPoint(this.path.getStartIndex());
    }

    @Override
    public Coordinate getEndPoint() {
        return this.path.extractPoint(this.path.getEndIndex());
    }

    @Override
    protected LocationAlongPath[] sortByDistance(List<Location> locations) {
        return locations.parallelStream()
                .map(l -> l.alongPath(this.path.project(l.point)))
                .sorted(Comparator.comparingDouble(l -> l.pathOffset))
                .toArray(LocationAlongPath[]::new);
    }

    @Override
    public double kmsToDegreesAlongPath(double kms) {
        double totalKms = this.lengthMeters / 1000;
        double travelDistancePropOfRoute = Double.min(1, kms / totalKms);
        return travelDistancePropOfRoute * (this.path.getEndIndex() - this.path.getStartIndex());
    }

    @Override
    public double degreesAlongPathToKms(double degs) {
        double totalKms = this.lengthMeters / 1000;
        double travelDistancePropOfRoute = Double.min(1, degs / (this.path.getEndIndex() - this.path.getStartIndex()));
        return travelDistancePropOfRoute * totalKms;
    }

    @Override
    public List<LocationAlongPath> getLocationsWithinLengthFromPoint(double lat, double lon, double distKms) {
        if (distKms < 0) throw new IllegalArgumentException("Negative distance: " + distKms);
        if (this.path == null) {
            return this.getLocationsSortedByDistance()
                    .stream()
                    .filter(l -> l.pathOffset < distKms)
                    .collect(Collectors.toList());
        }

        LocationAlongPath[] locations = this.getLocationsSortedByDistance().toArray(LocationAlongPath[]::new);
        double dist = this.kmsToDegreesAlongPath(distKms);
        Coordinate point = new Coordinate(lon, lat);
        double pointDistance = this.path.indexOf(point);

        // Find the first index to be included in the result
        int startIdx = Arrays.binarySearch(
                locations,
                new LocationAlongPath(-1, 0, point, pointDistance),
                Comparator.comparingDouble(l -> l.pathOffset)
        );
        if (startIdx < 0) startIdx = -1 * startIdx - 1;
        while (startIdx > 0 && locations[startIdx-1].pathOffset >= pointDistance) startIdx--;

        // Find the first index not to be included in the result
        int stopIdx = locations.length;
        if (this.path.getEndIndex() > dist + pointDistance) {
            stopIdx = Arrays.binarySearch(
                    locations,
                    new LocationAlongPath(-1, 0, null, pointDistance + dist),
                    Comparator.comparingDouble(l -> l.pathOffset)
            );
            if (stopIdx < 0) stopIdx = -1 * stopIdx - 1;
            while (stopIdx < locations.length - 1 && locations[stopIdx].pathOffset <= pointDistance) stopIdx++;
        }

        return Arrays.asList(Arrays.copyOfRange(locations, startIdx, stopIdx));
    }

    @Override
    public Coordinate[] getPathPointsAfter(double lat, double lon) {
        double idx = this.path.indexOf(new Coordinate(lon, lat));
        return this.path.extractLine(idx, this.path.getEndIndex()).getCoordinates();
    }

    @Override
    public Coordinate[] getPathPointsBetween(double startLat, double startLon, double endLat, double endLon) {
        double startIdx = this.path.project(new Coordinate(startLon, startLat));
        double stopIdx = this.path.project(new Coordinate(endLon, endLat));
        return this.path.extractLine(startIdx, stopIdx).getCoordinates();
    }

    @Override
    public Coordinate getPointAtOffsetFrom(double lat, double lon, double distKms) {
        if (distKms < 0) throw new IllegalArgumentException("Negative distance: " + distKms);
        double dist = this.kmsToDegreesAlongPath(distKms);
        Coordinate start = new Coordinate(lon, lat);
        double startDist = this.path.project(start);
        return this.path.extractPoint(startDist + dist);
    }

    @Override
    public double getKilometersBetween(double fromLat, double fromLon, double toLat, double toLon) {
        Coordinate from = new Coordinate(fromLon, fromLat);
        Coordinate to = new Coordinate(toLon, toLat);
        double distDegs = this.path.indexOf(to) - this.path.indexOf(from);
        return this.degreesAlongPathToKms(distDegs);
    }

    @Override
    public double getTotalDistanceKms() {
        return this.lengthMeters / 1000;
    }

    public LengthIndexedLine getPath() {
        if (this.path == null) throw new IllegalStateException("Empty path");
        return this.path;
    }

    @Override
    public List<Coordinate> getPathPoints() {
        if (this.path == null) throw new IllegalStateException("Empty path");
        return Arrays.asList(
                this.path.extractLine(
                        this.path.getStartIndex(),
                        this.path.getEndIndex()
                ).getCoordinates()
        );
    }
}
