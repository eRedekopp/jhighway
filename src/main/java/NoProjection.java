import org.locationtech.jts.geom.Coordinate;

/**
 * A map projection which makes no projection at all. For abstract spaces that aren't meant to represent
 * the planet's surface
 */
public class NoProjection implements MapProjection {
    @Override
    public Coordinate apply(Coordinate actual) {
        return apply(actual.y, actual.x);
    }

    public Coordinate apply(double lat, double lon) {
        return new Coordinate(lat, lon);
    }
}
