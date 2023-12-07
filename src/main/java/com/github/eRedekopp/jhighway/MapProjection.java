package com.github.eRedekopp.jhighway;

import org.locationtech.jts.geom.Coordinate;

public interface MapProjection {
    /**
     * @param actual The actual latitude and longitude of the location on a globe
     * @return The equivalent latitude and longitude in the projection
     */
    Coordinate apply(Coordinate actual);

    Coordinate apply(double lat, double lon);

    /**
     * @param projected A latitude and longitude that representing a projected location in this projection
     * @return The latitude and longitude reverted back to their un-projected values
     */
    Coordinate unapply(Coordinate projected);

    Coordinate unapply(double lat, double lon);
}
