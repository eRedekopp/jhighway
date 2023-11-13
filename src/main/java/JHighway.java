import com.graphhopper.GraphHopper;
import com.graphhopper.routing.Path;
import com.opencsv.exceptions.CsvValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

public class JHighway {

    private final GraphHopper graphHopper;

    private LocationContainer locations;

    private final Logger logger;

    public JHighway(
            String osmFilePath,
            String osmCompiledDirPath,
            String locationCsvPath,
            double centralMeridian
    ) throws CsvValidationException, IOException {
        this.logger = LoggerFactory.getLogger(JHighway.class);
        this.graphHopper = DataLoader.loadGraphHopper(osmFilePath, osmCompiledDirPath);
        this.locations = DataLoader.loadLocationsAsQuadtree(locationCsvPath, centralMeridian);
    }

    /**
     * Given two locations, find the shortest route (path) along highways
     *
     * @param start The starting point of the requested route
     * @param end The end point of the requested route
     * @return The path between the two locations
     * @throws RouteNotFoundException If no valid route can be found between the given locations
     */
    public Path getPath(Location start, Location end) throws RouteNotFoundException {
        return null; // TODO
    }

    /**
     * Given a path, find all the locations that are along the path within the given margin.
     *
     * @param path The path along which we are finding locations
     * @param margin The maximum distance in km that a returned location can be from the path
     * @return All locations within the margin from the given path
     */
    public List<Location> getLocationsAlongPath(Path path, double margin) {
        return null; // TODO
    }

    public static class RouteNotFoundException extends RuntimeException { }
}
