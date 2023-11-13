import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.index.quadtree.Quadtree;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Wrapper class for the JTS Quadtree specific to this application.
 */
public class LocationQuadTree implements LocationContainer {

    private final Quadtree quadtree;

    private final MapProjection projection;

    public LocationQuadTree(MapProjection projection) {
        this.quadtree = new Quadtree();
        this.projection = projection;
    }

    public LocationQuadTree(MapProjection projection, List<Location> locations) {
        this(projection);
        this.insert(locations);
    }

    public void insert(Location location) {
        Point projected = this.projection.apply(location.point);
        this.quadtree.insert(
                new Envelope(new Coordinate(projected.latitude, projected.longitude)),
                location
        );
    }

    public void insert(List<Location> locations) {
        for (Location l : locations) {
            this.insert(l);
        }
    }

    @SuppressWarnings("unchecked")
    public List<Location> queryRegion(Point topLeft, Point bottomRight) {
        topLeft = this.projection.apply(topLeft);
        bottomRight = this.projection.apply(bottomRight);
        Coordinate c1 = new Coordinate(topLeft.latitude, topLeft.longitude);
        Coordinate c2 = new Coordinate(bottomRight.latitude, bottomRight.longitude);
        Envelope envelope = new Envelope(c1, c2);
        return (List<Location>) this.quadtree.query(envelope)
                .stream()
                .filter(l -> {
                    Point p = ((Location) l).point;
                    return envelope.contains(p.latitude, p.longitude);
                })
                .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    public List<Location> getAsList() {
        return (List<Location>) this.quadtree.queryAll();
    }
}
