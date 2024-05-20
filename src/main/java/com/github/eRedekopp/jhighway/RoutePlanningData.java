package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;

import java.util.Arrays;
import java.util.List;

public abstract class RoutePlanningData {

    private final LocationAlongPath[] locationsSortedByDistance;

    public RoutePlanningData(List<Location> locations, Coordinate[] points) {
        this.initializePoints(points);
        this.locationsSortedByDistance = this.sortByDistance(locations);
    }

    /**
     * @return The starting point of this route.
     */
    public abstract Coordinate getStartPoint();

    /**
     * @return The end point of this route.
     */
    public abstract Coordinate getEndPoint();

    /**
     * Sort the locations based on their distance along the route.
     * I.e. for each location, find its closest point on the path,
     * then sort locations by how far along the path their associated
     * points are.
     *
     * @param locations A list of locations to be considered as potential stop candidates along this path.
     * @return The list sorted by distance as described above.
     */
    protected abstract LocationAlongPath[] sortByDistance(List<Location> locations);

    /**
     * Do anything required to initialize the points of this path
     * @param points
     */
    protected abstract void initializePoints(Coordinate[] points);

    /**
     * Find the point along the path nearest to the given point. Get all
     * locations along the path that are farther along the path than that
     * point but no farther than the point plus the given distance.
     * <p>
     * If the route consists of only a single point, this is equivalent to
     * `getLocationsSortedByDistance` unless the distance is less than 0.
     *
     * @param lat The latitude of the starting point.
     * @param lon The longitude of the starting point.
     * @param distKms The distance from the starting point through which to include locations.
     * @return The list of matching locations, sorted by distance.
     * @throws IllegalArgumentException if the distance in kms is less than 0.
     */
    public abstract List<LocationAlongPath> getLocationsWithinLengthFromPoint(
            double lat,
            double lon,
            double distKms
    ) throws IllegalArgumentException;

    public List<LocationAlongPath> getLocationsWithinLengthFromPoint(Coordinate point, double distKms) {
        return this.getLocationsWithinLengthFromPoint(point.y, point.x, distKms);
    }

    /**
     * Find the closest points along the path to the start and end coordinates,
     * and return the points along the path between them. If the two points have the
     * same nearest path point, return an array containing that point twice. Only the
     * literal path points are returned in the middle of the array, but the start or
     * end may be a computed point. This method always returns points in sequential order
     * starting from `this.getStartPoint` to `this.getEndPoint`, and may be backward if the
     * provided startPoint is after the provided endPoint.
     *
     * @param startLat The latitude of the starting point.
     * @param startLon The longitude of the starting point.
     * @param endLat The latitude of the end point.
     * @param endLon The longitude of the end point.
     * @return The path points between the start and end coordinates.
     */
    public abstract Coordinate[] getPathPointsBetween(double startLat, double startLon, double endLat, double endLon);

    public Coordinate[] getPathPointsBetween(Coordinate start, Coordinate end) {
        return this.getPathPointsBetween(start.y, start.x, end.y, end.x);
    }

    /**
     * Find the closest path point to the given coordinate, then find the point
     * along the path that is exactly the given number of kilometers past that
     * point. If the number of kilometers extends past the end of the path, return
     * only the end point.
     *
     * @param lat The latitude of the start point.
     * @param lon The longitude of the start point.
     * @param distKms The number of kilometers >=0 along the path whose corresponding path point should be returned.
     * @return The coordinate that is exactly `distKms` along the path past the given starting point.
     * @throws IllegalArgumentException if the distance is less than 0.
     */
    public abstract Coordinate getPointAtOffsetFrom(
            double lat,
            double lon,
            double distKms
    ) throws IllegalArgumentException;

    public Coordinate getPointAtOffsetFrom(Coordinate start, double distKms) throws IllegalArgumentException {
        return this.getPointAtOffsetFrom(start.y, start.x, distKms);
    }

    /**
     * Find the closest path points to the given start and end coordinates,
     * then return the distance in kilometers along the path between those
     * two points. If the end point is before the start point, return the
     * distance as a negative number.
     *
     * @param fromLat The latitude of the starting point.
     * @param fromLon The longitude of the starting point.
     * @param toLat The latitude of the end point.
     * @param toLon The longitude of the end point.
     * @return The distance along the path between the start and end points in kms.
     */
    public abstract double getKilometersBetween(double fromLat, double fromLon, double toLat, double toLon);

    public double getKilometersBetween(Coordinate start, Coordinate end) {
        return this.getKilometersBetween(start.y, start.x, end.y, end.x);
    }

    /**
     * @return The total distance of the path from start to finish.
     */
    public abstract double getTotalDistanceKms();

    /**
     * @return All the path points from start to finish.
     */
    public abstract List<Coordinate> getPathPoints();

    /**
     * Given a number of kilometers, return the approximate distance along the path given as lat,lon degrees.
     * (Since the path points are given as lat,lon coordinates, the distances on the path are given as degrees
     * not kilometers. Use this function to translate between the two)
     *
     * @param kms A distance in kilometers.
     * @return The approximate equivalent distance in degrees along the path.
     */
    public abstract double kmsToDegreesAlongPath(double kms);

    /**
     * Given a number of degrees along the path, return the approximate equivalent distance in kilometers.
     * (Since the path points are given as lat,lon coordinates, the distances on the path are given as degrees
     * not kilometers. Use this function to translate between the two)
     *
     * @param degs A distance in degrees lat,lon.
     * @return The approximate equivalent distance in kilometers.
     */
    public abstract double degreesAlongPathToKms(double degs);

    /**
     * Return the point that is the given number of kilometers along the path.
     * If the number of kilometers extends past the end of the path, return only
     * the end point.
     *
     * @param distKms The number of kilometers >=0 along the path whose corresponding path point should be returned.
     * @return The coordinate that is exactly `distKms` along the path, or the end point.
     * @throws IllegalArgumentException if the distance is less than 0.
     */
    public Coordinate getPointAtOffset(double distKms) throws IllegalArgumentException {
        Coordinate startPoint = this.getStartPoint();
        return this.getPointAtOffsetFrom(startPoint.y, startPoint.x, distKms);
    }


    /**
     * Find the closest point along the path to the given coordinate, and return the path from
     * that point to the end of the route.
     *
     * @param lat The latitude of the coordinate.
     * @param lon The longitude of the coordinate.
     * @return The path starting from the nearest point on the path to the given point and ending
     *  at the end of this route
     */
    public Coordinate[] getPathPointsAfter(double lat, double lon) {
        Coordinate start = this.getStartPoint();
        return this.getPathPointsBetween(
                start.getY(), start.getX(),
                lat, lon
        );
    }

    public Coordinate[] getPathPointsAfter(Coordinate start) {
        return this.getPathPointsAfter(start.y, start.x);
    }

    /**
     * Find the path point closest to the given coordinate, and return all points including and after that point.
     * If the route consists of only a single point, this is equivalent to `getLocationsSortedByDistance`
     *
     * @param lat The latitude of the starting point.
     * @param lon The longitude of the starting point.
     * @return All path points after the starting point.
     */
    public List<LocationAlongPath> getLocationsAfterPoint(double lat, double lon) {
        return this.getLocationsWithinLengthFromPoint(lat, lon, Double.POSITIVE_INFINITY);
    }

    public List<LocationAlongPath> getLocationsAfterPoint(Coordinate start) {
        return this.getLocationsAfterPoint(start.y, start.x);
    }

    /**
     * @return The list of all locations along this route sorted by distance along the path.
     */
    public List<LocationAlongPath> getLocationsSortedByDistance() {
        return Arrays.asList(this.locationsSortedByDistance);
    }
}
