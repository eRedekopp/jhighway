package com.github.eRedekopp.jhighway;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.opencsv.exceptions.CsvValidationException;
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

    private final Logger logger;

    public JHighway(
            String osmFilePath,
            String osmCompiledDirPath,
            String locationCsvPath
    ) throws CsvValidationException, IOException {
        this(
                osmFilePath,
                osmCompiledDirPath,
                locationCsvPath,
                true
        );
    }

    public JHighway(
            String osmFilePath,
            String osmCompiledDirPath,
            String locationCsvPath,
            boolean useProjection
    ) throws CsvValidationException, IOException {
        this.logger = LoggerFactory.getLogger(JHighway.class);
        this.graphHopper = DataLoader.loadGraphHopper(osmFilePath, osmCompiledDirPath);
        this.locations = DataLoader.loadLocationsAsQuadtree(locationCsvPath, useProjection);
    }

    public RoutePlanningData planRoute(Coordinate start, Coordinate end, double marginKm) throws RouteNotFoundException {
        ResponsePath ghPath = this.getPath(start, end);
        List<Location> locations = this.getLocationsAlongPath(ghPath, marginKm, true);
        return this.sortByDistanceAlongPath(ghPath, locations);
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
        GHResponse response = graphHopper.route(request);
        if (response.hasErrors()) {
            throw new RouteNotFoundException("from " + start + " to " + end + ". " + response.getErrors());
        }

        return response.getBest();
    }

    public List<Location> getLocationsWithinArea(Coordinate topLeft, Coordinate bottomRight, boolean undoProjection) {
        List<Location> locations = this.locations.queryRegion(topLeft, bottomRight);
        if (undoProjection) {
            locations = this.undoProjection(locations);
        }
        return locations;
    }

    /**
     * @param undoProjection Should we undo any map projections applied by JHighway? Use `true` if you will be
     *                       using the lat and lon of the returned Locations, or `false` if you only care about
     *                       their IDs. Using `true` comes with extra computational cost.
     * @return All locations stored in this JHighway
     */
    public List<Location> getLocations(boolean undoProjection) {
        List<Location> locations = this.locations.getAsList();
        if (undoProjection) {
            locations = this.undoProjection(locations);
        }
        return locations;
    }

    /**
     * Given a ResponsePath as returned by getPath, find all locations within `margin` of the path
     *
     * @param path The path
     * @param margin The maximum distance that a returned location can be from the path, in km
     * @param locationType The type of location to be returned
     * @param undoProjection Should we undo any map projections applied by JHighway? Use `true` if you will be
     *                       using the lat and lon of the returned Locations, or `false` if you only care about
     *                       their IDs. Using `true` comes with extra computational cost.
     * @return All locations that are within the margin from the path
     */
    public List<Location> getLocationsAlongPath(
            ResponsePath path,
            double margin,
            int locationType,
            boolean undoProjection
    ) {
        List<Coordinate> points = StreamSupport
                .stream(path.getPoints().spliterator(), true)
                .map(p -> new Coordinate(p.lon, p.lat))
                .collect(Collectors.toUnmodifiableList());
        List<Location> locations = this.locations.getLocationsAlongPath(points, margin, locationType);
        if (undoProjection) {
            locations = this.undoProjection(locations);
        }

        return locations;
    }

    /**
     * Given a ResponsePath as returned by getPath, find all locations within `margin` of the path
     *
     * @param path The path
     * @param margin The maximum distance that a returned location can be from the path, in km
     * @param undoProjection Should we undo any map projections applied by JHighway? Use `true` if you will be
     *                       using the lat and lon of the returned Locations, or `false` if you only care about
     *                       their IDs. Using `true` comes with extra computational cost.
     * @return All locations that are within the margin from the path
     */
    // TODO is there a way to eliminate this duplicate code?
    public List<Location> getLocationsAlongPath(ResponsePath path, double margin, boolean undoProjection) {
        List<Coordinate> points = StreamSupport
                .stream(path.getPoints().spliterator(), true)
                .map(p -> new Coordinate(p.lon, p.lat))
                .collect(Collectors.toUnmodifiableList());
        List<Location> locations = this.locations.getLocationsAlongPath(points, margin);
        if (undoProjection) {
            locations = this.undoProjection(locations);
        }

        return locations;
    }

    public RoutePlanningData sortByDistanceAlongPath(ResponsePath path, List<Location> locations) {
        GeometryFactory factory = new GeometryFactory();
        LengthIndexedLine line = new LengthIndexedLine( // LengthIndexedLine representing `path`
                factory.createLineString(
                        StreamSupport.stream(path.getPoints().spliterator(), true)
                                .map(p -> new Coordinate(p.lon, p.lat))
                                .toArray(Coordinate[]::new)
                )
        );
        LocationAlongPath[] locationsAlongPath = locations.parallelStream()
                .map(l -> l.alongPath(line.project(l.point)))
                .sorted(Comparator.comparingDouble(l -> l.pathOffset))
                .toArray(LocationAlongPath[]::new);
        return new RoutePlanningData(locationsAlongPath, line, path.getDistance());
    }

    private List<Location> undoProjection(List<Location> projected) {
        return projected.stream()
                .map(l -> l.withPoint(this.locations.getProjection().unapply(l.point)))
                .collect(Collectors.toUnmodifiableList());
    }

    public static class RouteNotFoundException extends RuntimeException {
        public RouteNotFoundException(String message) {
            super(message);
        }
    }
}
