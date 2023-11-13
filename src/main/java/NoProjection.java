/**
 * A map projection which makes no projection at all. For abstract spaces that aren't meant to represent
 * the planet's surface
 */
public class NoProjection implements MapProjection {
    @Override
    public Point apply(Point actual) {
        return actual;
    }
}
