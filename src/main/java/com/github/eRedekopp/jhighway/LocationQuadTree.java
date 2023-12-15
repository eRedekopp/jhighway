package com.github.eRedekopp.jhighway;

import org.locationtech.jts.algorithm.Distance;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.index.quadtree.Quadtree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Wrapper class for the JTS Quadtree specific to this application.
 */
public class LocationQuadTree implements LocationContainer {

    private final Logger logger;

    private final Quadtree quadtree;

    public LocationQuadTree() {
        this.quadtree = new Quadtree();
        this.logger = LoggerFactory.getLogger(LocationQuadTree.class);
    }

    public LocationQuadTree(List<Location> locations) {
        this();
        this.insert(locations);
    }

    public void insert(Location location) {
        this.quadtree.insert(
                new Envelope(location.point),
                location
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
        Envelope envelope = new Envelope(topLeft, bottomRight);
        return this.quadtree.query(envelope)
                .stream()
                .filter(l -> envelope.contains(((Location) l).point));
    }

    public List<Location> getLocationsAlongPath(Coordinate[] path, double margin) {
        if (path.length < 3) return List.of();
        margin = GeoUtils.kmsToDegrees(margin, path);
        Envelope boundingBox = this.getBoundingBoxForPath(path, margin);
        List<Location> candidates = this.queryRegion(
                new Coordinate(boundingBox.getMinX(), boundingBox.getMaxY()),
                new Coordinate(boundingBox.getMaxX(), boundingBox.getMinY())
        );
        return this.getLocationsAlongPath(path, candidates, margin);
    }

    // TODO is there a way to eliminate this duplicate code?
    public List<Location> getLocationsAlongPath(Coordinate[] path, double margin, int locationType) {
        if (path.length < 3) return List.of();
        margin = GeoUtils.kmsToDegrees(margin, path);
        Envelope boundingBox = this.getBoundingBoxForPath(path, margin);
        List<Location> candidates = this.queryRegion(
                new Coordinate(boundingBox.getMinX(), boundingBox.getMaxY()),
                new Coordinate(boundingBox.getMaxX(), boundingBox.getMinY()),
                locationType
        );
        return this.getLocationsAlongPath(path, candidates, margin);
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
}
