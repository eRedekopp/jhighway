import java.util.List;

/**
 * A container that can store Locations and query which ones exist in given regions
 */
public interface LocationContainer {

    /**
     * Insert one location into the container
     * @param location The location to insert
     */
    void insert(Location location);

    /**
     * Insert many locations into the container
     * @param locations The locations to insert
     */
    void insert(List<Location> locations);

    /**
     * Find all locations within the given bounding box
     *
     * @param topLeft The top left corner of the bounding box
     * @param bottomRight The bottom right corner of the bounding box
     * @return All locations within the bounding box
     */
    List<Location> queryRegion(Point topLeft, Point bottomRight);

    /**
     * @return All items in the container as a list
     */
    List<Location> getAsList();
}
