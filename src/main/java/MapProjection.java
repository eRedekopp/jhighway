public interface MapProjection {
    /**
     * @param actual The actual latitude and longitude of the location on a globe
     * @return The equivalent latitude and longitude in the projection
     */
    Point apply(Point actual);
}
