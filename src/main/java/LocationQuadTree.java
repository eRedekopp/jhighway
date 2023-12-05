import org.locationtech.jts.algorithm.Distance;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.index.quadtree.Quadtree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Wrapper class for the JTS Quadtree specific to this application.
 */
public class LocationQuadTree implements LocationContainer {

    private static final double ONE_DEGREE_LON_AT_EQUATOR_KMS = 111.321;

    private final Logger logger;

    private final Quadtree quadtree;

    private final MapProjection projection;

    public LocationQuadTree(MapProjection projection) {
        this.quadtree = new Quadtree();
        this.projection = projection;
        this.logger = LoggerFactory.getLogger(LocationQuadTree.class);
    }

    public LocationQuadTree(MapProjection projection, List<Location> locations) {
        this(projection);
        this.insert(locations);
    }

    public void insert(Location location) {
        Coordinate projected = this.projection.apply(location.point);
        this.quadtree.insert(
                new Envelope(projected),
                location.withPoint(projected)
        );
    }

    public void insert(List<Location> locations) {
        for (Location l : locations) {
            this.insert(l);
        }
    }

    public List<Location> queryRegion(Coordinate topLeft, Coordinate bottomRight) {
        return queryRegionAsStream(topLeft, bottomRight).collect(Collectors.toList());
    }

    public List<Location> queryRegion(Coordinate topLeft, Coordinate bottomRight, int locationType) {
        return queryRegionAsStream(topLeft, bottomRight)
                .filter(l -> l.type == locationType)
                .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private Stream<Location> queryRegionAsStream(Coordinate topLeft, Coordinate bottomRight) {
        topLeft = this.projection.apply(topLeft);
        bottomRight = this.projection.apply(bottomRight);
        Envelope envelope = new Envelope(topLeft, bottomRight);
        return this.quadtree.query(envelope)
                .stream()
                .filter(l -> envelope.contains(((Location) l).point));
    }

    public List<Location> getLocationsAlongPath(List<Coordinate> path, double margin) {
        Coordinate[] projectedPath = this.applyProjectionToPath(path);
        margin = this.kmsToDegrees(margin, projectedPath);
        Envelope boundingBox = this.getBoundingBoxForPath(projectedPath, margin);
        List<Location> candidates = this.queryRegion(
                new Coordinate(boundingBox.getMinX(), boundingBox.getMaxY()),
                new Coordinate(boundingBox.getMaxX(), boundingBox.getMinY())
        );
        return this.getLocationsAlongPath(projectedPath, candidates, margin);
    }

    // TODO is there a way to eliminate this duplicate code?
    public List<Location> getLocationsAlongPath(List<Coordinate> path, double margin, int locationType) {
        Coordinate[] projectedPath = this.applyProjectionToPath(path);
        margin = this.kmsToDegrees(margin, projectedPath);
        Envelope boundingBox = this.getBoundingBoxForPath(projectedPath, margin);
        List<Location> candidates = this.queryRegion(
                new Coordinate(boundingBox.getMinX(), boundingBox.getMaxY()),
                new Coordinate(boundingBox.getMaxX(), boundingBox.getMinY()),
                locationType
        );
        return this.getLocationsAlongPath(projectedPath, candidates, margin);
    }

    private double kmsToDegrees(double kms, Coordinate[] points) {
        return kms / getWidthOfDegreeLatitudeOnPath(points);
    }

    private double getWidthOfDegreeLatitudeOnPath(Coordinate[] points) {
        double widestLat = Arrays.stream(points).mapToDouble(p -> Math.abs(p.y)).min().orElseThrow();
        return Math.cos(Math.toRadians(widestLat)) * ONE_DEGREE_LON_AT_EQUATOR_KMS;
    }

    /**
     * @param projectedPath The points making up the path WITH THE PROJECTION APPLIED
     * @param candidates Candidate locations that have been filtered down by the quadtree
     * @param margin The maximum distance in km that a returned location can be from the path
     * @return The locations that are within `margin` of the path
     */
    private List<Location> getLocationsAlongPath(Coordinate[] projectedPath, List<Location> candidates, double margin) {
        return candidates.parallelStream()
                .filter(location -> Distance.pointToSegmentString(location.point, projectedPath) < margin)
                .collect(Collectors.toUnmodifiableList());
    }

    private Coordinate[] applyProjectionToPath(List<Coordinate> path) {
        return path.parallelStream().map(this.projection::apply).toArray(Coordinate[]::new);
    }

    /**
     * @param projectedPath The points making up the path WITH THE PROJECTION APPLIED
     * @param margin How much to expand the bounding box from the points
     * @return The bounding box for the path expanded by the margin
     */
    private Envelope getBoundingBoxForPath(Coordinate[] projectedPath, double margin) {
        Envelope boundingBox = new Envelope();
        for (Coordinate c: projectedPath) boundingBox.expandToInclude(c);
        boundingBox.expandBy(margin);
        return boundingBox;
    }

    @SuppressWarnings("unchecked")
    public List<Location> getAsList() {
        return (List<Location>) this.quadtree.queryAll();
    }

    public int size() {
        return this.quadtree.size();
    }

    public MapProjection getProjection() {
        return this.projection;
    }
}
