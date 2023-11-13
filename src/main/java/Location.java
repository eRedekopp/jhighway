public class Location {

    public final int id;

    public final int type;

    public final Point point;

    public Location(int id, double latitude, double longitude, int type) {
        this(id, type, new Point(latitude, longitude));
    }

    public Location(int id, int type, Point point) {
        this.id = id;
        this.type = type;
        this.point = point;
    }
}
