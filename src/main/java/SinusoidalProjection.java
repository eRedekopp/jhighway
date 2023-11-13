public class SinusoidalProjection implements MapProjection {

    private final double centralMeridian;

    public SinusoidalProjection(double centralMeridian) {
        this.centralMeridian = centralMeridian;
    }

    public Point apply(Point actual) {
        return new Point(
                actual.latitude,
                (actual.longitude - this.centralMeridian) * Math.cos(actual.latitude)
        );
    }

    public double getCentralMeridian() {
        return centralMeridian;
    }
}
