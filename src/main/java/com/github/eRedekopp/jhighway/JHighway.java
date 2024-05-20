package com.github.eRedekopp.jhighway;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.Parameters;
import com.graphhopper.util.shapes.GHPoint3D;
import com.opencsv.exceptions.CsvValidationException;
import org.jetbrains.annotations.NotNull;
import org.locationtech.jts.algorithm.Distance;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.linearref.LengthIndexedLine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
        this.graphHopper = DataLoader.loadGraphHopper(osmFilePath, osmCompiledDirPath, isPerformanceMode);
        this.locations = DataLoader.loadLocationsAsQuadtree(locationCsvPath);
        this.isPerformanceMode = isPerformanceMode;
    }

    public JHighway(
            @NotNull String osmFilePath,
            @NotNull String osmCompiledDirPath,
            @NotNull List<Location> locations,
            boolean isPerformanceMode
    ) {
        this.graphHopper = DataLoader.loadGraphHopper(osmFilePath, osmCompiledDirPath, isPerformanceMode);
        this.locations = new LocationQuadTree(locations);
        this.isPerformanceMode = isPerformanceMode;
    }

    public JHighway(
            @NotNull String osmFilePath,
            @NotNull String osmCompiledDirPath,
            boolean isPerformanceMode
    ) {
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
        GHRequest request = new GHRequest(start.y, start.x, end.y, end.x);
        request.setProfile("car");
        if (!isPerformanceMode) {
            request.setAlgorithm(Parameters.Algorithms.ASTAR_BI);
            request.putHint(Parameters.CH.DISABLE, true);
        }
        GHResponse response = graphHopper.route(request);
        if (response.hasErrors()) {
            throw new RouteNotFoundException("from " + start + " to " + end + ". " + response.getErrors());
        }

        return response.getBest();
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
