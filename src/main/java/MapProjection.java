import org.locationtech.jts.geom.Coordinate;

public interface MapProjection {
    /**
     * @param actual The actual latitude and longitude of the location on a globe
     * @return The equivalent latitude and longitude in the projection
     */
    Coordinate apply(Coordinate actual);

    Coordinate apply(double lat, double lon);
}
