public class Point {

    public final double latitude;

    public final double longitude;

    public Point(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    @Override
    public String toString() {
        return "Point{" +
                "lat=" + latitude +
                ", lon=" + longitude +
                '}';
    }
}
