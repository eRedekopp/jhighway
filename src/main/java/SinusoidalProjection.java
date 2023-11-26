import org.locationtech.jts.geom.Coordinate;

public class SinusoidalProjection implements MapProjection {

    private final double centralMeridian;

    public SinusoidalProjection(double centralMeridian) {
        this.centralMeridian = centralMeridian;
    }

    public Coordinate apply(Coordinate actual) {
        return this.apply(actual.y, actual.x);
    }

    public Coordinate apply(double latitude, double longitude) {
        return new Coordinate(
                (longitude - this.centralMeridian) * Math.cos(latitude),
                latitude
        );
    }

    public double getCentralMeridian() {
        return centralMeridian;
    }
}
