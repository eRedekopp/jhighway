import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.shapes.GHPoint;
import com.opencsv.exceptions.CsvValidationException;
import org.locationtech.jts.geom.Coordinate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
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
        this.logger = LoggerFactory.getLogger(JHighway.class);
        this.graphHopper = DataLoader.loadGraphHopper(osmFilePath, osmCompiledDirPath);
        this.locations = DataLoader.loadLocationsAsQuadtree(locationCsvPath);
    }

    /**
     * Given two locations, find the shortest route (path) along highways
     *
     * @param start The starting point of the requested route
     * @param end The end point of the requested route
     * @return The path between the two locations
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

    public List<Location> getLocationsAlongPath(ResponsePath path, double margin, int locationType) {
        List<Coordinate> points = StreamSupport
                .stream(path.getPoints().spliterator(), true)
                .map(p -> new Coordinate(p.lon, p.lat))
                .collect(Collectors.toUnmodifiableList());
        return this.locations.getLocationsAlongPath(points, margin, locationType);
    }

    // TODO is there a way to eliminate this duplicate code?
    public List<Location> getLocationsAlongPath(ResponsePath path, double margin) {
        List<Coordinate> points = StreamSupport
                .stream(path.getPoints().spliterator(), true)
                .map(p -> new Coordinate(p.lon, p.lat))
                .collect(Collectors.toUnmodifiableList());
        return this.locations.getLocationsAlongPath(points, margin);
    }

    public static class RouteNotFoundException extends RuntimeException {
        public RouteNotFoundException(String message) {
            super(message);
        }
    }
}
