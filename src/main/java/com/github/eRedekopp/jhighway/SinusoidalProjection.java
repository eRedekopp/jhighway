package com.github.eRedekopp.jhighway;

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

    @Override
    public Coordinate unapply(Coordinate projected) {
        return this.unapply(projected.y, projected.x);
    }

    @Override
    public Coordinate unapply(double lat, double lon) {
        return new Coordinate(
                this.centralMeridian + (lon / Math.cos(lat)),
                lat
        );
    }

    public double getCentralMeridian() {
        return centralMeridian;
    }
}
