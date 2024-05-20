package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;

public class Location {

    public final int id;

    public final int type;

    public final Coordinate point;

    public Location(int id, double latitude, double longitude, int type) {
        this(id, type, new Coordinate(longitude, latitude));
    }

    public Location(int id, int type, Coordinate point) {
        this.id = id;
        this.type = type;
        this.point = point;
    }

    public double getLatitude() {
        return this.point.y;
    }

    public double getLongitude() {
        return this.point.x;
    }

    public Location withPoint(Coordinate point) {
        return new Location(this.id, this.type, point);
    }

    public LocationAlongPath alongPath(double distanceAlongPath) {
        return new LocationAlongPath(this.id, this.type, this.point, distanceAlongPath);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Location)) return false;
        Location loc = (Location) obj;
        return loc.id == this.id
                && loc.type == this.type
                && loc.point.equals(this.point);
    }

    @Override
    public String toString() {
        return "Location{" +
                "id=" + id +
                ", type=" + type +
                ", point=" + point +
                '}';
    }
}
