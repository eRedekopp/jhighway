package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;
import java.util.List;

/**
 * A container that can store Locations and query which ones exist in given regions
 */
public interface LocationContainer {

    /**
     * Insert one location into the container. No map projection should be applied to the locations before insertion.
     * @param location The location to insert
     */
    void insert(Location location);

    /**
     * Insert many locations into the container. No map projection should be applied to the locations before insertion.
     * @param locations The locations to insert
     */
    void insert(List<Location> locations);

    /**
     * Find all locations within the given bounding box. Note: locations will have the map projection applied
     *
     * @param topLeft The top left corner of the bounding box with no projection applied
     * @param bottomRight The bottom right corner of the bounding box with no projection applied
     * @return All locations within the bounding box
     */
    List<Location> queryRegion(Coordinate topLeft, Coordinate bottomRight);

    /**
     * Find all locations of the specified type within the given bounding box.
     * Note: locations will have the map projection applied
     *
     * @param topLeft The top left corner of the bounding box with no projection applied
     * @param bottomRight The bottom right corner of the bounding box with no projection applied
     * @param locationType An int identifying the type of location to be considered
     * @return All locations within the bounding box
     */
    List<Location> queryRegion(Coordinate topLeft, Coordinate bottomRight, int locationType);

    /**
     * Given a path, find all the locations that are along the path within the given margin.
     * Note: locations will have the map projection applied
     *
     * @param path The points representing path along which we are finding locations. No map projections should be
     *             applied to the points before calling this function
     * @param margin The maximum distance in km that a returned location can be from the path
     * @return All locations within the margin from the given path
     */
    List<Location> getLocationsAlongPath(List<Coordinate> path, double margin);

    /**
     * Given a path, find all the locations of the given type that are along the path within the given margin.
     * Note: locations will have the map projection applied
     *
     * @param path The path along which we are finding locations. No map projections should be applied to the points
     *             before calling this function
     * @param margin The maximum distance in km that a returned location can be from the path
     * @param locationType An int identifying the type of location to be considered
     * @return All locations of the given type within the margin from the given path
     */
    List<Location> getLocationsAlongPath(List<Coordinate> path, double margin, int locationType);

    /**
     * @return All items in the container as a list.  Note: locations will have the map projection applied
     */
    List<Location> getAsList();

    /**
     * @return The number of elements in this container
     */
    int size();

    /**
     * @return The map projection used for points in this container
     */
    MapProjection getProjection();
}
