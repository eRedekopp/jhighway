package com.github.eRedekopp.jhighway;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.matching.MapMatching;
import com.graphhopper.storage.index.Snap;
import com.graphhopper.util.PMap;
import com.graphhopper.util.Parameters;
import com.graphhopper.util.PointList;
import com.graphhopper.util.exceptions.PointNotFoundException;
import com.graphhopper.util.shapes.GHPoint3D;
import com.opencsv.exceptions.CsvValidationException;
import org.jetbrains.annotations.NotNull;
import org.locationtech.jts.algorithm.Distance;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.linearref.LengthIndexedLine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class JHighway {

    private final GraphHopper graphHopper;

    private final LocationContainer locations;

    private final boolean isPerformanceMode;

    private final Logger logger = LoggerFactory.getLogger(JHighway.class);

    public JHighway(
            @NotNull String osmFilePath,
            @NotNull String osmCompiledDirPath,
            @NotNull String locationCsvPath,
            boolean isPerformanceMode
    ) throws CsvValidationException, IOException {
        this(
                osmFilePath,
                osmCompiledDirPath,
                DataLoader.loadLocationsAsQuadtree(locationCsvPath),
                isPerformanceMode
        );
    }

    public JHighway(
            @NotNull String osmFilePath,
            @NotNull String osmCompiledDirPath,
            @NotNull LocationQuadTree locations,
            boolean isPerformanceMode
    ) throws IOException {
        if (!new File(osmFilePath).isFile()) throw new IOException("Cannot find OSM file at path: " + osmFilePath);
        try {
            this.graphHopper = DataLoader.loadGraphHopper(osmFilePath, osmCompiledDirPath, isPerformanceMode);
        }
        catch (RuntimeException e) {
            throw new IOException(e);
        }
        this.locations = locations;
        this.isPerformanceMode = isPerformanceMode;
    }

    public JHighway(
            @NotNull String osmFilePath,
            @NotNull String osmCompiledDirPath,
            @NotNull List<Location> locations,
            boolean isPerformanceMode
    ) throws IOException {
        this(
                osmFilePath,
                osmCompiledDirPath,
                new LocationQuadTree(locations),
                isPerformanceMode
        );
    }

    public JHighway(
            @NotNull String osmFilePath,
            @NotNull String osmCompiledDirPath,
            boolean isPerformanceMode
    ) throws IOException {
        this(osmFilePath, osmCompiledDirPath, List.of(), isPerformanceMode);
    }

    public void insert(Location location) {
        this.locations.insert(location);
    }

    public RoutePlanningData planRoute(Coordinate start, Coordinate end, double marginKm) throws RouteNotFoundException {
        ResponsePath ghPath = this.getPath(start, end);
        List<Location> locations = this.getLocationsAlongPath(ghPath, marginKm);
        return this.sortByDistanceAlongPath(ghPath, locations);
    }

    public RoutePlanningData planRoute(double fromLat, double fromLon, double toLat, double toLon, double marginKm) throws RouteNotFoundException {
        return this.planRoute(new Coordinate(fromLon, fromLat), new Coordinate(toLon, toLat), marginKm);
    }

    /**
     * Given two locations, find the shortest route (path) along highways
     *
     * @param start The starting point of the requested route
     * @param end The end point of the requested route
     * @return The path between the two locations as a GraphHopper ResponsePath
     * @throws RouteNotFoundException If no valid route can be found between the given locations
     */
    public ResponsePath getPath(Coordinate start, Coordinate end) throws RouteNotFoundException {
        logger.info("Processing path from " + start + " to " + end);

        if (start.equals(end)) {
            PointList points = new PointList(1, false);
            points.add(start.y, start.x);
            ResponsePath response = new ResponsePath();
            response.setPoints(points);
            return response;
        }
        GHResponse response = this.graphHopper.route(this.makeRequest(start.y, start.x, end.y, end.x));

        // If one of the points wasn't on a road, drive to the nearest point on a road then drive directly to the point
        if (response.hasErrors()) {
            if (
                    response.getErrors().size() > 2
                            || response.getErrors().stream().anyMatch(e -> !(e instanceof PointNotFoundException))
            ) {
                throw new RouteNotFoundException("From " + start + " to " + end + ". " + response.getErrors());
            }
            else {
                return this.makeSnappedPath(
                        start,
                        response.getErrors().stream().noneMatch(e -> e.getMessage().contains("point 0")),
                        end,
                        response.getErrors().stream().noneMatch(e -> e.getMessage().contains("point 1"))
                );
            }
        }
        else {
            return response.getBest();
        }
    }

    private ResponsePath makeSnappedPath(Coordinate start, boolean isStartOnPath, Coordinate end, boolean isEndOnPath) {
        if (isStartOnPath && isEndOnPath) throw new IllegalArgumentException("Both points on path");
        PMap pmap = new PMap(1);
        pmap.putObject("profile", "car");
        MapMatching matching = MapMatching.fromGraphHopper(this.graphHopper, pmap);
        Coordinate startSnap = start, endSnap = end;
        if (!isStartOnPath) startSnap = this.getSnapCoordinate(start, matching);
        if (!isEndOnPath) endSnap = this.getSnapCoordinate(end, matching);

        GHResponse response = graphHopper.route(
                this.makeRequest(startSnap.y, startSnap.x, endSnap.y, endSnap.x)
        );
        if (response.hasErrors()) {
            throw new RouteNotFoundException("Errors finding snapped route: " + response.getErrors());
        }
        else {
            PointList snappedPathPoints = response.getBest().getPoints();
            double distance = response.getBest().getDistance();
            PointList resultPoints = new PointList(response.getBest().getPoints().size() + 2, false);
            if (!isStartOnPath) {
                resultPoints.add(start.y, start.x);
                distance += 1000 * GeoUtils.haversineLengthKms(new Coordinate[]{
                        start,
                        new Coordinate(snappedPathPoints.get(0).lon, snappedPathPoints.get(0).lat)
                });
            }
            resultPoints.add(snappedPathPoints);
            if (!isEndOnPath) {
                resultPoints.add(end.y, end.x);
                distance += 1000 * GeoUtils.haversineLengthKms(new Coordinate[]{
                        end,
                        new Coordinate(
                                snappedPathPoints.get(snappedPathPoints.size() - 1).lon,
                                snappedPathPoints.get(snappedPathPoints.size() - 1).lat
                        )
                });
            }

            ResponsePath path = new ResponsePath();
            path.setPoints(resultPoints);
            path.setDistance(distance);
            return path;
        }
    }

    private Coordinate getSnapCoordinate(Coordinate point, MapMatching matching)  {
        List<Snap> snapCandidates = matching.findCandidateSnaps(point.y, point.x);
        if (snapCandidates.isEmpty()) {
            throw new RouteNotFoundException("No snaps found for point: " + point);
        }
        Snap snap = snapCandidates.get(0);
        return new Coordinate(snap.getSnappedPoint().lon, snap.getSnappedPoint().lat);
    }

    private GHRequest makeRequest(double startLat, double startLon, double endLat, double endLon) {
        GHRequest request = new GHRequest(startLat, startLon, endLat, endLon);
        request.setProfile("car");
        if (!this.isPerformanceMode) {
            request.setAlgorithm(Parameters.Algorithms.ASTAR_BI);
            request.putHint(Parameters.CH.DISABLE, true);
        }
        return request;
    }

    public List<Location> getLocationsWithinArea(Coordinate topLeft, Coordinate bottomRight) {
        return this.locations.queryRegion(topLeft, bottomRight);
    }

    /**
     * @return All locations stored in this JHighway
     */
    public List<Location> getLocations() {
        return this.locations.getAsList();
    }

    /**
     * Given a ResponsePath as returned by getPath, find all locations within `margin` of the path
     *
     * @param path The path
     * @param margin The maximum distance that a returned location can be from the path, in km
     * @param locationType The type of location to be returned
     * @return All locations that are within the margin from the path
     */
    public List<Location> getLocationsAlongPath(
            ResponsePath path,
            double margin,
            int locationType
    ) {
        Coordinate[] points = StreamSupport
                .stream(path.getPoints().spliterator(), true)
                .map(p -> new Coordinate(p.lon, p.lat))
                .toArray(Coordinate[]::new);
        return this.locations.getLocationsAlongPath(points, margin, locationType);
    }

    /**
     * Given a ResponsePath as returned by getPath, find all locations within `margin` of the path
     *
     * @param path The path
     * @param margin The maximum distance that a returned location can be from the path, in km
     * @return All locations that are within the margin from the path
     */
    // TODO is there a way to eliminate this duplicate code?
    public List<Location> getLocationsAlongPath(ResponsePath path, double margin) {
        Coordinate[] points = StreamSupport
                .stream(path.getPoints().spliterator(), true)
                .map(p -> new Coordinate(p.lon, p.lat))
                .toArray(Coordinate[]::new);
        return this.locations.getLocationsAlongPath(points, margin);
    }

    public RoutePlanningData sortByDistanceAlongPath(ResponsePath path, List<Location> locations) {
        if (path.getPoints().size() == 1) {
            GHPoint3D ghPoint = path.getPoints().get(0);
            Coordinate coord = new Coordinate(ghPoint.lon, ghPoint.lat);
            return new PointRoutePlanningData(locations, coord);
        }
        else {
            return new PathRoutePlanningData(
                    locations,
                    StreamSupport.stream(path.getPoints().spliterator(), true)
                            .map(p -> new Coordinate(p.lon, p.lat))
                            .toArray(Coordinate[]::new),
                    path.getDistance()
            );
        }
    }

    public static class RouteNotFoundException extends RuntimeException {
        public RouteNotFoundException(String message) {
            super(message);
        }
    }
}
