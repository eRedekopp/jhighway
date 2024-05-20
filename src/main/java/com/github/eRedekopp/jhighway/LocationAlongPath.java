package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;

public class LocationAlongPath extends Location {

    public final double pathOffset;

    public LocationAlongPath(int id, double latitude, double longitude, int type, double pathOffset) {
        super(id, latitude, longitude, type);
        this.pathOffset = pathOffset;
    }

    public LocationAlongPath(int id, int type, Coordinate point, double pathOffset) {
        super(id, type, point);
        this.pathOffset = pathOffset;
    }

    @Override
    public boolean equals(Object other) {
        if (!super.equals(other)) return false;
        else if (!(other instanceof LocationAlongPath)) return false;
        else return ((LocationAlongPath) other).pathOffset == this.pathOffset;
    }

    @Override
    public String toString() {
        return "LocationAlongPath{" +
                "pathOffset=" + pathOffset +
                ", id=" + id +
                ", type=" + type +
                ", point=" + point +
                '}';
    }
}
