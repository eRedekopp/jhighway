package com.github.eRedekopp.jhighway;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Coordinate;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PointRoutePlanningDataTest {

    private static final double POINT_LAT = 45.699530;

    private static final double POINT_LON = -108.086535;

    private static final Coordinate POINT = new Coordinate(POINT_LON, POINT_LAT);

    private static final double LOCATION_NEAR_LAT = 46.0;

    private static final double LOCATION_NEAR_LON = -108.0;

    public static final int NEAR_ID = 0;
    private static final Location LOCATION_NEAR = new Location(
            NEAR_ID,
            LOCATION_NEAR_LAT,
            LOCATION_NEAR_LON,
            0
    );

    private static final double LOCATION_NEAR_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{
            POINT,
            LOCATION_NEAR.point
    });

    private static final double LOCATION_MID_LAT = 43.0;

    private static final double LOCATION_MID_LON = -110.0;

    public static final int MID_ID = 1;
    private static final Location LOCATION_MID = new Location(
            MID_ID,
            LOCATION_MID_LAT,
            LOCATION_MID_LON,
            0
    );

    private static final double LOCATION_MID_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{
            POINT,
            LOCATION_MID.point
    });

    private static final double LOCATION_FAR_LAT = 48.9;

    private static final double LOCATION_FAR_LON = -100.0;

    public static final int FAR_ID = 2;
    private static final Location LOCATION_FAR = new Location(
            FAR_ID,
            LOCATION_FAR_LAT,
            LOCATION_FAR_LON,
            0
    );

    private static final double LOCATION_FAR_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{
            POINT,
            LOCATION_FAR.point
    });

    private static final double ANOTHER_LAT = 50.0;

    private static final double ANOTHER_LON = -99.0;

    List<Arguments> POINTS = List.of(
            Arguments.of(POINT_LAT, POINT_LON),
            Arguments.of(LOCATION_NEAR_LAT, LOCATION_NEAR_LON),
            Arguments.of(LOCATION_FAR_LAT, LOCATION_FAR_LON),
            Arguments.of(0.0, 0.0)
    );

    List<Arguments> START_AND_END_POINTS = List.of(
            Arguments.of(
                    POINT_LAT, POINT_LON,
                    POINT_LAT, POINT_LON
            ),
            Arguments.of(
                    POINT_LAT, POINT_LON,
                    ANOTHER_LAT, ANOTHER_LON
            ),
            Arguments.of(
                    LOCATION_MID_LAT, LOCATION_MID_LON,
                    POINT_LAT, POINT_LON
            ),
            Arguments.of(
                    LOCATION_NEAR_LAT, LOCATION_NEAR_LON,
                    LOCATION_FAR_LAT, LOCATION_FAR_LON
            )
    );

    static final double[] POSITIVE_DISTANCES = new double[]{0.0, 0.0001, 1.0, 100.0, 100000.0, Double.POSITIVE_INFINITY};

    static final double[] NEGATIVE_DISTANCES = new double[]{-0.0001, -1.0, -100.0, -100000.0, Double.NEGATIVE_INFINITY};

    private static RoutePlanningData route;

    @BeforeAll
    public static void beforeAll() {
        route = new PointRoutePlanningData(
                List.of(
                        LOCATION_FAR,
                        LOCATION_NEAR,
                        LOCATION_MID
                ),
                POINT
        );
    }

    @BeforeEach
    void beforeEach() {
        beforeAll();
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @Nested
    class TestDistances {
        @Test
        void testHasZeroDistance() {
            assertEquals(0, route.getTotalDistanceKms());
        }

        Stream<Arguments> provideStartAndEndPoints() {
            return START_AND_END_POINTS.stream();
        }
        @ParameterizedTest
        @MethodSource("provideStartAndEndPoints")
        void testGetDistanceBetweenAlwaysReturnsZero(double fromLat, double fromLon, double toLat, double toLon) {
            assertEquals(0, route.getKilometersBetween(fromLat, fromLon, toLat, toLon));
        }

        private Stream<Arguments> provideKmsAndDegs() {
            return Stream.of(
                    Arguments.of(
                            Math.cos(Math.toRadians(POINT_LAT)) * GeoUtils.ONE_DEGREE_LON_AT_EQUATOR_KMS,
                            1
                    ),
                    Arguments.of(
                            2100.321
                                    * Math.cos(Math.toRadians(POINT_LAT))
                                    * GeoUtils.ONE_DEGREE_LON_AT_EQUATOR_KMS,
                            2100.321
                    ),
                    Arguments.of(
                            -10
                                    * Math.cos(Math.toRadians(POINT_LAT))
                                    * GeoUtils.ONE_DEGREE_LON_AT_EQUATOR_KMS,
                            -10
                    )
            );
        }
        @ParameterizedTest
        @MethodSource("provideKmsAndDegs")
        void testKmsToDegs(double kms, double degs) {
            assertEquals(degs, route.kmsToDegreesAlongPath(kms));
        }

        @ParameterizedTest
        @MethodSource("provideKmsAndDegs")
        void testDegsToKms(double kms, double degs) {
            assertEquals(kms, route.degreesAlongPathToKms(degs));
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @Nested
    class TestPathPoints {
        @Test
        void testStartPointIsOnlyCoord() {
            assertEquals(POINT, route.getStartPoint());
        }

        @Test
        void testEndPointIsOnlyCoord() {
            assertEquals(POINT, route.getEndPoint());
        }

        @Test
        void testHasExactlyOnePoint() {
            List<Coordinate> points = route.getPathPoints();
            assertEquals(1, points.size());
            assertEquals(POINT, points.get(0));
        }

        private Stream<Arguments> provideStartAndEndPoints() {
            return START_AND_END_POINTS.stream();
        }
        @ParameterizedTest
        @MethodSource("provideStartAndEndPoints")
        void testGetPathPointsBetweenAlwaysReturnsTheSamePoint(
                double startLat,
                double startLon,
                double endLat,
                double endLon
        ) {
            Coordinate[] result = route.getPathPointsBetween(startLat, startLon, endLat, endLon);
            assertEquals(1, result.length);
            assertEquals(POINT, result[0]);
        }

        Stream<Arguments> providePoints() {
            return POINTS.stream();
        }
        @ParameterizedTest
        @MethodSource("providePoints")
        void testGetPathPointsAfterAlwaysReturnsSamePoint(double lat, double lon) {
            Coordinate[] result = route.getPathPointsAfter(lat, lon);
            assertEquals(1, result.length);
            assertEquals(POINT, result[0]);
        }

        private Stream<Arguments> providePositiveDistances() {
            return Arrays.stream(POSITIVE_DISTANCES).boxed().map(Arguments::of);
        }
        @ParameterizedTest
        @MethodSource("providePositiveDistances")
        void testGetPointAtOffsetReturnsSamePointAtAllNonNegativeDistances(double distKms) {
            Coordinate point = route.getPointAtOffset(distKms);
            assertEquals(POINT, point);
        }

        private Stream<Arguments> provideNegativeDistances() {
            return Arrays.stream(NEGATIVE_DISTANCES).boxed().map(Arguments::of);
        }
        @ParameterizedTest
        @MethodSource("provideNegativeDistances")
        void testGetPointAtOffsetThrowsForAllNegativeDistances(double distKms) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> route.getPointAtOffset(distKms)
            );
        }

        private Stream<Arguments> providePointsAndDistances(double[] distances) {
            Stream.Builder<Arguments> args = Stream.builder();
            for (Arguments pts : POINTS) {
                for (double dist : distances) {
                    args.accept(Arguments.of(
                            pts.get()[0],
                            pts.get()[1],
                            dist
                    ));
                }
            }
            return args.build();
        }
        private Stream<Arguments> providePointsAndPositiveDistances() {
            return providePointsAndDistances(POSITIVE_DISTANCES);
        }
        @ParameterizedTest
        @MethodSource("providePointsAndPositiveDistances")
        void testGetPointAtOffsetFromAlwaysReturnsSamePointForAnyPointAndPositiveDistance(
                double lat,
                double lon,
                double distKms
        ) {
            assertEquals(POINT, route.getPointAtOffsetFrom(lat, lon, distKms));
        }

        private Stream<Arguments> providePointsAndNegativeDistances() {
            return providePointsAndDistances(NEGATIVE_DISTANCES);
        }
        @ParameterizedTest
        @MethodSource("providePointsAndNegativeDistances")
        void testGetPointAtOffsetFromAlwaysThrowsForAnyPointAndNegativeDistance(
                double lat,
                double lon,
                double distKms
        ) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> route.getPointAtOffsetFrom(lat, lon, distKms)
            );
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @Nested
    class TestLocations {

        @Test
        void testHasThreeLocations() {
            assertEquals(3, route.getLocationsSortedByDistance().size());
        }

        @Test
        void testLocationsSortedCorrectly() {
            assertEquals(NEAR_ID, route.getLocationsSortedByDistance().get(0).id);
            assertEquals(MID_ID, route.getLocationsSortedByDistance().get(1).id);
            assertEquals(FAR_ID, route.getLocationsSortedByDistance().get(2).id);
        }

        private LocationAlongPath findLocationWithId(int id) {

            return route.getLocationsSortedByDistance()
                    .stream()
                    .filter(l -> l.id == id)
                    .findFirst()
                    .orElseThrow();
        }
        private Stream<Arguments> provideExpectedAndActualLocations() {
            return Stream.of(
                    Arguments.of(LOCATION_NEAR, findLocationWithId(NEAR_ID)),
                    Arguments.of(LOCATION_MID, findLocationWithId(MID_ID)),
                    Arguments.of(LOCATION_FAR, findLocationWithId(FAR_ID))
            );
        }
        @ParameterizedTest
        @MethodSource("provideExpectedAndActualLocations")
        void testLocationTranslatedToLocationAlongPathCorrectly(Location loc, LocationAlongPath alongPath) {
            assertEquals(loc.type, alongPath.type);
            assertEquals(loc.point, alongPath.point);
            assertEquals(loc.id, alongPath.id);
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetLocationsWithinLengthFromPoint {

            @ParameterizedTest
            @ValueSource(doubles = {-0.001, -1, -100000, Double.NEGATIVE_INFINITY})
            void testLocationsWithinNegativeDistanceThrows(double distKms) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getLocationsWithinLengthFromPoint(POINT_LAT, POINT_LON, distKms)
                );
            }

            private Stream<Arguments> provideDistancesMatchingAllLocations() {
                return Stream.of(
                        Arguments.of(POINT_LAT, POINT_LON, LOCATION_FAR_KMS),
                        Arguments.of(POINT_LAT, POINT_LON, LOCATION_FAR_KMS + 0.01),
                        Arguments.of(POINT_LAT, POINT_LON, LOCATION_FAR_KMS + 1000),
                        Arguments.of(POINT_LAT, POINT_LON, 5000),
                        Arguments.of(
                                POINT_LAT,
                                POINT_LON,
                                GeoUtils.EARTH_CIRCUMFERENCE_KMS / 2
                        ),
                        Arguments.of(POINT_LAT, POINT_LON, Double.POSITIVE_INFINITY),
                        /////
                        Arguments.of(ANOTHER_LAT, ANOTHER_LON, LOCATION_FAR_KMS),
                        Arguments.of(ANOTHER_LAT, ANOTHER_LON, LOCATION_FAR_KMS + 0.01),
                        Arguments.of(ANOTHER_LAT, ANOTHER_LON, LOCATION_FAR_KMS + 1000),
                        Arguments.of(ANOTHER_LAT, ANOTHER_LON, 5000),
                        Arguments.of(
                                ANOTHER_LAT,
                                ANOTHER_LON,
                                GeoUtils.EARTH_CIRCUMFERENCE_KMS / 2
                        ),
                        Arguments.of(ANOTHER_LAT, ANOTHER_LON, Double.POSITIVE_INFINITY)
                );
            }
            @ParameterizedTest
            @MethodSource("provideDistancesMatchingAllLocations")
            void testAllLocationsShouldMatch(double lat ,double lon, double distKms) {
                List<LocationAlongPath> matches =
                        route.getLocationsWithinLengthFromPoint(lat, lon, distKms);
                assertEquals(3, matches.size());
                assertEquals(NEAR_ID, matches.get(0).id);
                assertEquals(MID_ID, matches.get(1).id);
                assertEquals(FAR_ID, matches.get(2).id);
            }

            Stream<Arguments> providePoints() {
                return POINTS.stream();
            }
            @ParameterizedTest
            @MethodSource("providePoints")
            void testGetLocationsAfterPointAlwaysReturnsAllLocations(double lat, double lon) {
                List<LocationAlongPath> result = route.getLocationsAfterPoint(lat, lon);
                assertEquals(3, result.size());
                assertEquals(NEAR_ID, result.get(0).id);
                assertEquals(MID_ID, result.get(1).id);
                assertEquals(FAR_ID, result.get(2).id);
            }
        }
    }
}