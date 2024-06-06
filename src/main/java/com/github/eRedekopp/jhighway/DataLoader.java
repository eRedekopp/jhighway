package com.github.eRedekopp.jhighway;

import com.graphhopper.GraphHopper;
import com.graphhopper.GraphHopperConfig;
import com.graphhopper.config.CHProfile;
import com.graphhopper.config.Profile;

import com.graphhopper.util.PMap;
import com.opencsv.CSVReaderHeaderAware;
import com.opencsv.exceptions.CsvValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class DataLoader {

    private static final Logger logger = LoggerFactory.getLogger(DataLoader.class);

    /**
     * Load data from the provided locations CSV file.
     * The location data file must have the following headers:
     * <ul>
     *     <li>"id" a unique int identifying the location</li>
     *     <li>"type" an integer indicating the type of location, or all 0s if there is no difference</li>
     *     <li>"latitude" the location's latitude as a floating point value</li>
     *     <li>"longitude" the location's longitude as a floating point value</li>
     * </ul>
     *
     * @param locationDataPath The path to the csv file with the location data
     * @throws IOException If something goes wrong reading the file
     * @throws CsvValidationException If the file does not have the expected data in the correct format
     */
    public static LocationQuadTree loadLocationsAsQuadtree(
            String locationDataPath
    ) throws IOException, CsvValidationException {
        List<Location> locations = new LinkedList<>();
        logger.info("Loading location CSV data from " + locationDataPath);
        try (CSVReaderHeaderAware reader = new CSVReaderHeaderAware(new FileReader(locationDataPath))) {
            for (Map<String, String> line = reader.readMap(); line != null; line = reader.readMap()) {
                int id, type;
                double latitude, longitude;
                try {
                    id = Integer.parseInt(line.get("id"));
                    type = Integer.parseInt(line.get("type"));
                    latitude = Double.parseDouble(line.get("latitude"));
                    longitude = Double.parseDouble(line.get("longitude"));
                    locations.add(new Location(id, latitude, longitude, type));
                }
                catch (NumberFormatException e) {
                    CsvValidationException newEx = new CsvValidationException(e.getMessage() + "; line = " + line);
                    newEx.setStackTrace(e.getStackTrace());
                    throw newEx;
                }
            }
        }
        catch (CsvValidationException e) {
            logger.error("Error reading from CSV file: ", e);
            throw e;
        }

        LocationQuadTree quadtree = new LocationQuadTree();
        quadtree.insert(locations);
        logger.info("Successfully loaded " + quadtree.size() + " entries.");
        return quadtree;
    }

    /**
     * Import OSM highway data into GraphHopper. If no compiled highway data is available, it will be compiled. This
     * might take a long time, especially for large OSM files.
     *
     * @param osmFilePath The path to the .osm.pbf file containing the desired map data
     * @param compiledGraphPath The path to the folder containing compiled highway data, or the folder to be
     *                          filled with compiled data if none is available
     * @throws IllegalStateException If the function has already been called
     * @throws IllegalArgumentException If the provided OSM file or compiled path is invalid
     */
    public static GraphHopper loadGraphHopper(
            String osmFilePath,
            String compiledGraphPath,
            boolean isPerformanceMode
    ) throws IllegalStateException, IllegalArgumentException {
        PMap configMap = new PMap();
        configMap.putObject("index.max_region_search", 1);
        configMap.putObject("graph.location", compiledGraphPath);
        configMap.putObject("datareader.file", osmFilePath);
        configMap.putObject("datareader.instructions", false);
        configMap.putObject("import.osm.ignored_highways", "");
        GraphHopper graphHopper = new GraphHopper();
        graphHopper.init(new GraphHopperConfig(configMap));
        graphHopper.setProfiles(new Profile("car").setVehicle("car").setTurnCosts(false));
        if (isPerformanceMode) {
            graphHopper.getCHPreparationHandler().setCHProfiles(new CHProfile("car"));
        }
        logger.info("Importing or loading highway data. OSM file: " + osmFilePath + " Graph dir: " + compiledGraphPath);
        graphHopper.importOrLoad();
        logger.info("Done importing highway data");
        return graphHopper;
    }
}
