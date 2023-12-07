package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;

/**
 * A map projection which makes no projection at all. For abstract spaces that aren't meant to represent
 * the planet's surface
 */
public class NoProjection implements MapProjection {
    @Override
    public Coordinate apply(Coordinate actual) {
        return this.apply(actual.y, actual.x);
    }

    public Coordinate apply(double lat, double lon) {
        return new Coordinate(lon, lat);
    }

    @Override
    public Coordinate unapply(Coordinate projected) {
        return this.unapply(projected.y, projected.x);
    }

    @Override
    public Coordinate unapply(double lat, double lon) {
        return new Coordinate(lon, lat);
    }
}
