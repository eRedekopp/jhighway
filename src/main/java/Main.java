import com.graphhopper.ResponsePath;
import com.opencsv.exceptions.CsvValidationException;
import org.locationtech.jts.geom.Coordinate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class Main {

    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    private static JHighway jhighway;

    public static void main(String[] args) throws CsvValidationException, IOException {
        logger.info("Loading file...");
        long startTime = System.currentTimeMillis();
        jhighway = new JHighway(
                "/student/err291/us-latest.osm.pbf",
                "/student/err291/gh-cache",
                "/student/err291/allstays-and-restareas.csv",
                false
        );
        long stopTime = System.currentTimeMillis();
        logger.info("Done in " + ((stopTime - startTime) / 1000) +  " seconds");
        doSomeLengthIndexedLineTests();
    }

    private static void doSomeLengthIndexedLineTests() throws IOException {
        logger.info("Finding path...");
        double fromLat = 47.590848, fromLon = -122.305592, toLat = 32.790368, toLon = -80.032036;
        long startTime = System.currentTimeMillis();
        ResponsePath path = jhighway.getPath(
                new Coordinate(fromLon, fromLat),
                new Coordinate(toLon, toLat)
        );
        long stopTime = System.currentTimeMillis();
        logger.info(
                "Found path with " + path.getPoints().size() + " points in " + (stopTime - startTime)
                        + " milliseconds. Distance is " + path.getDistance() + " meters with "
                        + path.getLegs().size() + " legs"
        );

        logger.info("Finding stops along path...");
        startTime = System.currentTimeMillis();
        List<Location> locations = jhighway.getLocationsAlongPath(path, 10, false);
        stopTime = System.currentTimeMillis();
        logger.info("Found " + locations.size() + " stops in " + (stopTime - startTime) + " milliseconds");

        logger.info("Sorting stops by distance...");
        startTime = System.currentTimeMillis();
        RoutePlanningData result = jhighway.sortByDistanceAlongPath(path, locations);
        stopTime = System.currentTimeMillis();
        logger.info("Sorted locations in " + (stopTime - startTime) + " milliseconds");

        Display.showResults(
                "Only locations within 500kms of Seattle toward Charleston",
                result.getPathPoints(),
                result.getLocationsWithinLengthFromPoint(fromLat, fromLon, 500)
        );

        Display.showResults(
                "Only locations within 250kms of the rest area 500kms east of Seattle",
                result.getPathPoints(),
                result.getLocationsWithinLengthFromPoint(45.342284, -118.235697, 250)
        );

        Display.showResults(
                "Only locations after Knoxville TN",
                result.getPathPoints(),
                result.getLocationsAfterPoint(36.008785, -83.811921)
        );
    }

    private static void doSomeQuadtreeTests() throws IOException {
        List<Location> locations = jhighway.getLocationsWithinArea(
                new Coordinate(-98.413548, 33.778506),
                new Coordinate(-95.941624, 31.858242),
                true
        );
        Display.showResults("Locations roughly around Dallas TX", locations);
    }

    private static void doSomeFullTests() throws IOException {
        doOneTest(
                "Amarillo TX to Lubbock TX",
                35.2023628310001,
                -101.843662037,
                33.5843933520001,
                -101.843750403
        );
        doOneTest(
                "San Fransisco CA to Philadelphia PA",
                37.7669235540001,
                -122.442449569,
                39.951358504,
                -75.1609854289999
        );
        doOneTest(
                "Minot ND to Bismarck ND",
                48.2389766530001,
                -101.306862,
                46.812470112,
                -100.769524467
        );
        doOneTest(
                "Seattle WA to Charleston SC",
                47.590848,
                -122.305592,
                32.790368,
                -80.032036
        );
    }

    private static void doOneTest(String message, double fromLat, double fromLon, double toLat, double toLon) throws IOException {
        logger.info("Running test: " + message);
        logger.info("Finding path...");
        long startTime = System.currentTimeMillis();
        ResponsePath path = jhighway.getPath(
                new Coordinate(fromLon, fromLat),
                new Coordinate(toLon, toLat)
        );
        long stopTime = System.currentTimeMillis();
        logger.info("Found path with " + path.getPoints().size() + " points in " + (stopTime - startTime) + " milliseconds");

        logger.info("Finding stops along path...");
        startTime = System.currentTimeMillis();
        List<Location> locations = jhighway.getLocationsAlongPath(path, 10, false);
        stopTime = System.currentTimeMillis();
        logger.info("Found " + locations.size() + " stops in " + (stopTime - startTime) + " milliseconds");

        logger.info("Sorting stops by distance...");
        startTime = System.currentTimeMillis();
        RoutePlanningData result = jhighway.sortByDistanceAlongPath(path, locations);
        stopTime = System.currentTimeMillis();
        logger.info("Sorted locations in " + (stopTime - startTime) + " milliseconds");

        Display.showResults(
                message,
                result
        );
    }

}
