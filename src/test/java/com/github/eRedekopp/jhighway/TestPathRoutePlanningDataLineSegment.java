package com.github.eRedekopp.jhighway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.locationtech.jts.geom.Coordinate;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class TestPathRoutePlanningDataLineSegment {

    public static final Coordinate ORIGIN = new Coordinate(0, 0);

    double DEG_DELTA = 0.002; // 0.002deg = about 220m at the equator. This was the best I could get it to do.

    PathRoutePlanningData route;


    final double LAT_1 = -5;

    final double LON_1 = 5;

    final Coordinate POINT_1 = new Coordinate(LON_1, LAT_1);

    final double LAT_2 = 1;

    final double LON_2 = -8;

    final Coordinate POINT_2 = new Coordinate(LON_2, LAT_2);

    final Coordinate MIDPOINT = new Coordinate((LON_1 + LON_2) / 2, (LAT_1 + LAT_2) / 2);

    final double LINE_SLOPE = (LAT_2 - LAT_1) / (LON_2 - LON_1);

    final Coordinate JUST_PAST_POINT_1 = new Coordinate(LON_1 + 0.001, LAT_1 + 0.001 * LINE_SLOPE);

    final Coordinate PAST_POINT_1 = new Coordinate(LON_1 + 1, LAT_1 + LINE_SLOPE);

    final Coordinate JUST_PAST_POINT_2 = new Coordinate(LON_2 - 0.001, LAT_2 - 0.001 * LINE_SLOPE);

    final Coordinate PAST_POINT_2 = new Coordinate(LON_2 - 1, LAT_2 - LINE_SLOPE);

    final Coordinate LINE_VERY_CLOSE_TO_POINT_1 = new Coordinate(LON_1 - 0.001, LAT_1 - 0.001 * LINE_SLOPE);

    final Coordinate LINE_CLOSE_TO_POINT_1 = new Coordinate(LON_1 - 1, LAT_1 - LINE_SLOPE);

    final Coordinate LINE_VERY_CLOSE_TO_POINT_2 = new Coordinate(LON_2 + 0.001, LAT_2 + 0.001 * LINE_SLOPE);

    final Coordinate LINE_CLOSE_TO_POINT_2 = new Coordinate(LON_2 + 1, LAT_2 + LINE_SLOPE);

    final Coordinate NEAREST_LINE_POINT_TO_ORIGIN = new Coordinate(-1.0243902439024382, -2.2195121951219514);

    final Coordinate ORIGIN_REFLECTED = new Coordinate(-2.048780487804878, -4.439024390243903);

    final Coordinate X_INTERCEPT = new Coordinate(-35.0 / 6, 0);

    final double LINE_LENGTH_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{POINT_1, POINT_2});

    final double LINE_LENGTH_DEGS = Math.sqrt(Math.pow(LAT_1 - LAT_2, 2) + Math.pow(LON_1 - LON_2, 2));

    final Coordinate[] COORDS = new Coordinate[]{POINT_1, POINT_2};

    final int LOCATION_TYPE = 0;

    final int LOC_MIDPOINT_ID = 0;

    final Location LOC_MIDPOINT = new Location(LOC_MIDPOINT_ID, MIDPOINT.y, MIDPOINT.x, LOCATION_TYPE);

    final int LOC_ORIGIN_ID = 1;

    final Location LOC_ORIGIN = new Location(LOC_ORIGIN_ID, ORIGIN.y, ORIGIN.x, LOCATION_TYPE);

    final int LOC_ORIGIN_REFLECTED_ID = 4;

    final Location LOC_ORIGIN_REFLECTED = new Location(
            LOC_ORIGIN_REFLECTED_ID,
            ORIGIN_REFLECTED.y,
            ORIGIN_REFLECTED.x,
            LOCATION_TYPE
    );

    final int LOC_PAST_END_ID = 2;

    final Location LOC_PAST_END = new Location(LOC_PAST_END_ID, PAST_POINT_2.y, PAST_POINT_2.x, LOCATION_TYPE);

    final int LOC_PAST_START_ID = 3;

    final Location LOC_PAST_START = new Location(LOC_PAST_START_ID, PAST_POINT_1.y, PAST_POINT_1.x, LOCATION_TYPE);

    @BeforeEach
    void beforeEach() {
        route = new PathRoutePlanningData(
                List.of(LOC_PAST_END, LOC_ORIGIN, LOC_PAST_START, LOC_MIDPOINT, LOC_ORIGIN_REFLECTED),
                COORDS,
                GeoUtils.haversineLengthKms(COORDS) * 1000
        );
    }

    @Nested
    class TestPathPoints {
        @Test
        void testHasCorrectStartPoint() {
            assertEquals(POINT_1, route.getStartPoint());
        }

        @Test
        void testHasCorrectEndPoint() {
            assertEquals(POINT_2, route.getEndPoint());
        }

        @Test
        void testHasCorrectPoints() {
            List<Coordinate> result = route.getPathPoints();
            assertEquals(2, result.size());
            assertEquals(POINT_1, result.get(0));
            assertEquals(POINT_2, result.get(1));
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPathPointsAfter {
            private Stream<Arguments> providePointsShouldMatchBothPathPoints() {
                return Stream.of(
                        Arguments.of(POINT_1),
                        Arguments.of(JUST_PAST_POINT_1),
                        Arguments.of(PAST_POINT_1),
                        Arguments.of(new Coordinate(LON_1, LAT_1 - 10)),
                        Arguments.of(new Coordinate(1000, -1000))
                );
            }

            @ParameterizedTest
            @MethodSource("providePointsShouldMatchBothPathPoints")
            void testShouldReturnBothPathPoints(Coordinate point) {
                Coordinate[] result = route.getPathPointsAfter(point);
                assertEquals(2, result.length);
                assertEquals(POINT_1, result[0]);
                assertEquals(POINT_2, result[1]);
            }

            private Stream<Arguments> providePointsShouldOnlyMatchSecondPoint() {
                return Stream.of(
                        Arguments.of(POINT_2),
                        Arguments.of(JUST_PAST_POINT_2),
                        Arguments.of(PAST_POINT_2),
                        Arguments.of(new Coordinate(LAT_2, LON_2 + 100)),
                        Arguments.of(new Coordinate(-254, 855))
                );
            }

            @ParameterizedTest
            @MethodSource("providePointsShouldOnlyMatchSecondPoint")
            void testShouldReturnOnlySecondPoint(Coordinate point) {
                Coordinate[] result = route.getPathPointsAfter(point);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(POINT_2, result[0], Arrays.toString(result));
                assertEquals(POINT_2, result[1], Arrays.toString(result));
            }

            private Stream<Arguments> provideComputedStartPoints() {
                return Stream.of(
                        Arguments.of(LINE_VERY_CLOSE_TO_POINT_1, LINE_VERY_CLOSE_TO_POINT_1),
                        Arguments.of(LINE_CLOSE_TO_POINT_1, LINE_CLOSE_TO_POINT_1),
                        Arguments.of(MIDPOINT, MIDPOINT),
                        Arguments.of(LINE_VERY_CLOSE_TO_POINT_2, LINE_VERY_CLOSE_TO_POINT_2),
                        Arguments.of(LINE_CLOSE_TO_POINT_2, LINE_CLOSE_TO_POINT_2),
                        Arguments.of(ORIGIN, NEAREST_LINE_POINT_TO_ORIGIN)
                );
            }

            @ParameterizedTest
            @MethodSource("provideComputedStartPoints")
            void testShouldStartAtComputedPoint(Coordinate startArg, Coordinate startExpected) {
                Coordinate[] result = route.getPathPointsAfter(startArg);
                assertEquals(2, result.length);
                assertEquals(startExpected.x, result[0].x, DEG_DELTA);
                assertEquals(startExpected.y, result[0].y, DEG_DELTA);
                assertEquals(POINT_2.x, result[1].x, DEG_DELTA);
                assertEquals(POINT_2.y, result[1].y, DEG_DELTA);
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPathPointsBetween {
            private Stream<Arguments> provideStartAndEndPointsShouldMatchBothPathPoints() {
                return Stream.of(
                        Arguments.of(POINT_1, POINT_2),
                        Arguments.of(JUST_PAST_POINT_1, POINT_2),
                        Arguments.of(PAST_POINT_1, PAST_POINT_2),
                        Arguments.of(POINT_1, JUST_PAST_POINT_2),
                        Arguments.of(
                                new Coordinate(1000, -1000),
                                new Coordinate(-254, 855)
                        )
                );
            }

            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldMatchBothPathPoints")
            void testShouldMatchBothPoints(Coordinate start, Coordinate end) {
                Coordinate[] result = route.getPathPointsBetween(start, end);
                assertEquals(2, result.length);
                assertEquals(POINT_1, result[0]);
                assertEquals(POINT_2, result[1]);

                result = route.getPathPointsBetween(end, start);
                assertEquals(2, result.length);
                assertEquals(POINT_2, result[0]);
                assertEquals(POINT_1, result[1]);
            }

            private Stream<Arguments> provideStartAndEndPointsShouldMatchOnlyFirstPoint() {
                return Stream.of(
                        Arguments.of(POINT_1, POINT_1),
                        Arguments.of(POINT_1, PAST_POINT_1),
                        Arguments.of(
                                new Coordinate(1000, LAT_1),
                                new Coordinate(LON_1, -1000)
                        ),
                        Arguments.of(
                                new Coordinate(1431, -1234),
                                new Coordinate(6, -6)
                        )
                );
            }

            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldMatchOnlyFirstPoint")
            void testShouldMatchOnlyFirstPoint(Coordinate start, Coordinate end) {
                Coordinate[] result = route.getPathPointsBetween(start, end);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(POINT_1, result[0], Arrays.toString(result));
                assertEquals(POINT_1, result[1], Arrays.toString(result));

                result = route.getPathPointsBetween(end, start);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(POINT_1, result[0], Arrays.toString(result));
                assertEquals(POINT_1, result[1], Arrays.toString(result));
            }

            private Stream<Arguments> provideStartAndEndPointsShouldMatchOnlySecondPoint() {
                return Stream.of(
                        Arguments.of(POINT_2, POINT_2),
                        Arguments.of(POINT_2, PAST_POINT_2),
                        Arguments.of(
                                new Coordinate(-1423, LAT_2),
                                new Coordinate(LON_2, 1000)
                        )
                );
            }

            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldMatchOnlySecondPoint")
            void testShouldOnlyMatchSecondPoint(Coordinate start, Coordinate end) {
                Coordinate[] result = route.getPathPointsBetween(start, end);
                assertEquals(2, result.length);
                assertEquals(POINT_2, result[0]);
                assertEquals(POINT_2, result[1]);

                result = route.getPathPointsBetween(end, start);
                assertEquals(2, result.length);
                assertEquals(POINT_2, result[0]);
                assertEquals(POINT_2, result[1]);
            }

            private Stream<Arguments> provideComputedPointsAlongLine() {
                return Stream.of(
                        Arguments.of(
                                LINE_VERY_CLOSE_TO_POINT_1, LINE_VERY_CLOSE_TO_POINT_1,
                                LINE_CLOSE_TO_POINT_1, LINE_CLOSE_TO_POINT_1
                        ),
                        Arguments.of(
                                LINE_CLOSE_TO_POINT_1, LINE_CLOSE_TO_POINT_1,
                                LINE_CLOSE_TO_POINT_2, LINE_CLOSE_TO_POINT_2
                        ),
                        Arguments.of(
                                MIDPOINT, MIDPOINT,
                                POINT_2, POINT_2
                        ),
                        Arguments.of(
                                LINE_CLOSE_TO_POINT_2, LINE_CLOSE_TO_POINT_2,
                                PAST_POINT_2, POINT_2
                        ),
                        Arguments.of(
                                ORIGIN, NEAREST_LINE_POINT_TO_ORIGIN,
                                LINE_VERY_CLOSE_TO_POINT_2, LINE_VERY_CLOSE_TO_POINT_2
                        )
                );
            }

            @ParameterizedTest
            @MethodSource("provideComputedPointsAlongLine")
            void testShouldMatchComputedPoints(
                    Coordinate startArg,
                    Coordinate startExpected,
                    Coordinate endArg,
                    Coordinate endExpected
            ) {
                Coordinate[] result = route.getPathPointsBetween(startArg, endArg);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(startExpected.x, result[0].x, DEG_DELTA, Arrays.toString(result));
                assertEquals(startExpected.y, result[0].y, DEG_DELTA, Arrays.toString(result));
                assertEquals(endExpected.x, result[1].x, DEG_DELTA, Arrays.toString(result));
                assertEquals(endExpected.y, result[1].y, DEG_DELTA, Arrays.toString(result));

                route.getPathPointsBetween(endArg, startArg);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(startExpected.x, result[0].x, DEG_DELTA, Arrays.toString(result));
                assertEquals(startExpected.y, result[0].y, DEG_DELTA, Arrays.toString(result));
                assertEquals(endExpected.x, result[1].x, DEG_DELTA, Arrays.toString(result));
                assertEquals(endExpected.y, result[1].y, DEG_DELTA, Arrays.toString(result));
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPointAtOffset {

            private Stream<Arguments> provideDistancesAndExpectedPoints() {
                return Stream.of(
                        Arguments.of(0, POINT_1),
                        Arguments.of(LINE_LENGTH_KMS, POINT_2),
                        Arguments.of(
                                LINE_LENGTH_KMS / 2,
                                MIDPOINT
                        ),
                        Arguments.of(
                                GeoUtils.haversineLengthKms(new Coordinate[]{
                                        new Coordinate(LON_1 - 1, LAT_1 - LINE_SLOPE),
                                        POINT_1
                                }),
                                new Coordinate(LON_1 - 1, LAT_1 - LINE_SLOPE)
                        ),
                        Arguments.of(
                                GeoUtils.haversineLengthKms(new Coordinate[]{
                                        new Coordinate(LON_2 + 1, LAT_2 + LINE_SLOPE),
                                        POINT_1
                                }),
                                new Coordinate(LON_2 + 1, LAT_2 + LINE_SLOPE)
                        ),
                        Arguments.of(10000000, POINT_2),
                        Arguments.of(Double.POSITIVE_INFINITY, POINT_2)
                );
            }

            @ParameterizedTest
            @MethodSource("provideDistancesAndExpectedPoints")
            void testPositiveDistances(double distKms, Coordinate expected) {
                Coordinate result = route.getPointAtOffset(distKms);
                assertEquals(expected.x, result.x, DEG_DELTA);
                assertEquals(expected.y, result.y, DEG_DELTA);
            }

            @ParameterizedTest
            @ValueSource(doubles = {-0.0001, -1, -1234, -10000000, Double.NEGATIVE_INFINITY})
            void testShouldThrowForNegativeArgument(double distKms) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getPointAtOffset(distKms)
                );
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPointAtOffsetFrom {

            private Stream<Arguments> providePointsDistancesAndExpectedPoints() {
                return Stream.of(
                        Arguments.of(POINT_1, 0, POINT_1),
                        Arguments.of(POINT_1, LINE_LENGTH_KMS, POINT_2),
                        Arguments.of(
                                POINT_1,
                                LINE_LENGTH_KMS / 2,
                                MIDPOINT
                        ),
                        Arguments.of(
                                POINT_1,
                                GeoUtils.haversineLengthKms(new Coordinate[]{
                                        new Coordinate(LON_1 - 1, LAT_1 - LINE_SLOPE),
                                        POINT_1
                                }),
                                new Coordinate(LON_1 - 1, LAT_1 - LINE_SLOPE)
                        ),
                        Arguments.of(
                                POINT_1,
                                GeoUtils.haversineLengthKms(new Coordinate[]{
                                        new Coordinate(LON_2 + 1, LAT_2 + LINE_SLOPE),
                                        POINT_1
                                }),
                                new Coordinate(LON_2 + 1, LAT_2 + LINE_SLOPE)
                        ),
                        Arguments.of(POINT_1, 10000000, POINT_2),
                        Arguments.of(POINT_1, Double.POSITIVE_INFINITY, POINT_2),
                        Arguments.of(
                                new Coordinate(1000, -1000),
                                0,
                                POINT_1
                        ),
                        Arguments.of(MIDPOINT, 0, MIDPOINT),
                        Arguments.of(MIDPOINT, LINE_LENGTH_KMS / 2, POINT_2),
                        Arguments.of(MIDPOINT, 10000000, POINT_2),
                        Arguments.of(
                                MIDPOINT,
                                GeoUtils.haversineLengthKms(new Coordinate[]{
                                        new Coordinate(MIDPOINT.x - 1, MIDPOINT.y - LINE_SLOPE),
                                        MIDPOINT
                                }),
                                new Coordinate(MIDPOINT.x - 1, MIDPOINT.y - LINE_SLOPE)
                        ),
                        Arguments.of(POINT_2, 1, POINT_2),
                        Arguments.of(POINT_2, Double.POSITIVE_INFINITY, POINT_2)
                );
            }

            @ParameterizedTest
            @MethodSource("providePointsDistancesAndExpectedPoints")
            void testPointsAndPositiveDistances(Coordinate startPoint, double distKms, Coordinate expectedPoint) {
                Coordinate result = route.getPointAtOffsetFrom(startPoint.y, startPoint.x, distKms);
                assertEquals(expectedPoint.x, result.x, DEG_DELTA);
                assertEquals(expectedPoint.y, result.y, DEG_DELTA);
            }

            private Stream<Arguments> providePointsAndNegativeDistances() {
                return Stream.of(
                        Arguments.of(POINT_1, -0.0001),
                        Arguments.of(POINT_1, -1),
                        Arguments.of(POINT_1, -100),
                        Arguments.of(POINT_1, -10000000),
                        Arguments.of(POINT_1, Double.NEGATIVE_INFINITY),
                        /////
                        Arguments.of(ORIGIN, -0.0001),
                        Arguments.of(ORIGIN, -1),
                        Arguments.of(ORIGIN, -100),
                        Arguments.of(ORIGIN, -10000000),
                        Arguments.of(ORIGIN, Double.NEGATIVE_INFINITY)
                );
            }

            @ParameterizedTest
            @MethodSource("providePointsAndNegativeDistances")
            void testShouldAlwaysThrowForNegativeDistance(Coordinate startPoint, double distKms) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getPointAtOffsetFrom(startPoint.y, startPoint.x, distKms)
                );
            }
        }
    }

    @Nested
    class TestDistances {

        @Test
        void testHasCorrectTotalDistance() {
            assertEquals(LINE_LENGTH_KMS, route.getTotalDistanceKms());
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestKmsAndDegrees {
            private Stream<Arguments> provideKmsAndDegrees() {
                return Stream.of(
                        Arguments.of(0, 0),
                        Arguments.of(LINE_LENGTH_KMS, LINE_LENGTH_DEGS),
                        Arguments.of(LINE_LENGTH_KMS / 13.2, LINE_LENGTH_DEGS / 13.2)
                );
            }

            @ParameterizedTest
            @MethodSource("provideKmsAndDegrees")
            void testKmsToDegs(double kms, double degs) {
                double delta = degs * 0.005;
                assertEquals(degs, route.kmsToDegreesAlongPath(kms), delta);
                assertEquals(degs, route.kmsToDegreesAlongPath(kms), delta);
                assertEquals(-1 * degs, route.kmsToDegreesAlongPath(-1 * kms), delta);
            }

            @ParameterizedTest
            @MethodSource("provideKmsAndDegrees")
            void testDegsToKms(double kms, double degs) {
                double delta = kms * 0.005;
                assertEquals(kms, route.degreesAlongPathToKms(degs), delta);
                assertEquals(-1 * kms, route.degreesAlongPathToKms(-1 * degs), delta);
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetKilometersBetween {
            @Test
            void testSameLocationIsZeroDistanceOnPathPoint() {
                assertEquals(0, route.getKilometersBetween(LINE_CLOSE_TO_POINT_2, LINE_CLOSE_TO_POINT_2));
            }

            @Test
            void testSameLocationIsZeroDistanceOffPathPoints() {
                assertEquals(0, route.getKilometersBetween(ORIGIN, ORIGIN));
            }

            @Test
            void testWholePath() {
                assertEquals(LINE_LENGTH_KMS, route.getKilometersBetween(POINT_1, POINT_2));
                assertEquals(-1 * LINE_LENGTH_KMS, route.getKilometersBetween(POINT_2, POINT_1));
            }

            @Test
            void testHalfway() {
                assertEquals(LINE_LENGTH_KMS / 2, route.getKilometersBetween(POINT_1, MIDPOINT));
                assertEquals(LINE_LENGTH_KMS / 2, route.getKilometersBetween(MIDPOINT, POINT_2));
            }

            @Test
            void testShortDistance() {
                double expected = GeoUtils.haversineLengthKms(new Coordinate[]{
                        POINT_1,
                        LINE_CLOSE_TO_POINT_1
                });
                double delta = 0.005 * expected;
                assertEquals(expected, route.getKilometersBetween(POINT_1, LINE_CLOSE_TO_POINT_1), delta);
                assertEquals(-1 * expected, route.getKilometersBetween(LINE_CLOSE_TO_POINT_1, POINT_1), delta);
            }

            private Stream<Arguments> providePointsAndExpectedDistances() {
                return Stream.of(
                        Arguments.of(PAST_POINT_1, POINT_2, LINE_LENGTH_KMS),
                        Arguments.of(POINT_1, PAST_POINT_2, LINE_LENGTH_KMS),
                        Arguments.of(JUST_PAST_POINT_1, PAST_POINT_2, LINE_LENGTH_KMS),
                        Arguments.of(MIDPOINT, JUST_PAST_POINT_2, LINE_LENGTH_KMS / 2),
                        Arguments.of(
                                ORIGIN,
                                MIDPOINT,
                                GeoUtils.haversineLengthKms(new Coordinate[]{MIDPOINT, NEAREST_LINE_POINT_TO_ORIGIN})
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsAndExpectedDistances")
            void testComputedPoints(Coordinate p1, Coordinate p2, double expectedKms) {
                double delta = 0.005 * expectedKms;
                assertEquals(expectedKms, route.getKilometersBetween(p1, p2), delta);
                assertEquals(-1 * expectedKms, route.getKilometersBetween(p2, p1), delta);
            }
        }
    }

    @Nested
    class TestLocations {

        @Test
        void testHasCorrectNumberOfLocations() {
            assertEquals(5, route.getLocationsSortedByDistance().size());
        }

        void testIsSortedCorrectly(List<LocationAlongPath> result) {
            assertEquals(LOC_PAST_START_ID, result.get(0).id);
            assertEquals(
                    Stream.of(LOC_ORIGIN_ID, LOC_ORIGIN_REFLECTED_ID).sorted().collect(Collectors.toList()),
                    Stream.of(result.get(1), result.get(2)).map(l -> l.id).sorted().collect(Collectors.toList())
            );
            assertEquals(LOC_MIDPOINT_ID, result.get(3).id);
            assertEquals(LOC_PAST_END_ID, result.get(4).id);
        }
        @Test
        void testSortedLocationsCorrectly() {
            List<LocationAlongPath> result = route.getLocationsSortedByDistance();
            testIsSortedCorrectly(result);
        }

        private void testOneLocation(int id, double distanceDegs, Coordinate point, List<LocationAlongPath> locations) {
            LocationAlongPath loc = locations.stream().filter(l -> l.id == id).findFirst().orElseThrow();
            assertEquals(point, loc.point);
            assertEquals(LOCATION_TYPE, loc.type);
            assertEquals(distanceDegs, loc.pathOffset, DEG_DELTA);
        }
        @Test
        void testCreatedLocationsAlongPathCorrectly() {
            List<LocationAlongPath> result = route.getLocationsSortedByDistance();
            this.testOneLocation(LOC_PAST_START_ID, 0, PAST_POINT_1, result);
            this.testOneLocation(LOC_PAST_END_ID, LINE_LENGTH_DEGS, PAST_POINT_2, result);
            this.testOneLocation(LOC_MIDPOINT_ID, LINE_LENGTH_DEGS / 2, MIDPOINT, result);
            this.testOneLocation(
                    LOC_ORIGIN_ID,
                    Math.sqrt(
                            Math.pow(NEAREST_LINE_POINT_TO_ORIGIN.x - POINT_1.x, 2)
                                    + Math.pow(NEAREST_LINE_POINT_TO_ORIGIN.y - POINT_1.y, 2)
                    ),
                    ORIGIN,
                    result
            );
            this.testOneLocation(
                    LOC_ORIGIN_REFLECTED_ID,
                    Math.sqrt(
                            Math.pow(NEAREST_LINE_POINT_TO_ORIGIN.x - POINT_1.x, 2)
                                    + Math.pow(NEAREST_LINE_POINT_TO_ORIGIN.y - POINT_1.y, 2)
                    ),
                    ORIGIN_REFLECTED,
                    result
            );
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetLocationsWithinLengthFromPoint {

            private Stream<Arguments>  provideStartPointsAndDistancesShouldMatchNone() {
                return Stream.of(
                        Arguments.of(LINE_VERY_CLOSE_TO_POINT_1, LINE_LENGTH_KMS / 4),
                        Arguments.of(X_INTERCEPT, LINE_LENGTH_KMS / 8)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartPointsAndDistancesShouldMatchNone")
            void testShouldMatchNone(Coordinate start, double distKms) {
                assertEquals(0, route.getLocationsWithinLengthFromPoint(start, distKms).size());
            }

            private Stream<Arguments> provideStartPointsAndDistancesShouldOnlyMatchMiddleLocations() {
                return Stream.of(
                        Arguments.of(LINE_VERY_CLOSE_TO_POINT_1, LINE_LENGTH_KMS / 2),
                        Arguments.of(NEAREST_LINE_POINT_TO_ORIGIN, LINE_LENGTH_KMS / 4),
                        Arguments.of(
                                NEAREST_LINE_POINT_TO_ORIGIN,
                                GeoUtils.haversineLengthKms(new Coordinate[]{NEAREST_LINE_POINT_TO_ORIGIN, MIDPOINT})
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartPointsAndDistancesShouldOnlyMatchMiddleLocations")
            void testShouldOnlyMatchMiddleLocations(Coordinate startPoint, double distKms) {
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(startPoint, distKms);
                assertEquals(3, result.size());
                assertTrue(Stream.of(LOC_ORIGIN, LOC_ORIGIN_REFLECTED).anyMatch(l -> result.get(0).id == l.id));
                assertEquals(LOC_MIDPOINT_ID, result.get(2).id);
            }

            private Stream<Arguments> provideStartPointsAndDistancesShouldMatchAllLocations() {
                return Stream.of(
                        Arguments.of(POINT_1, LINE_LENGTH_KMS),
                        Arguments.of(JUST_PAST_POINT_1, LINE_LENGTH_KMS),
                        Arguments.of(JUST_PAST_POINT_1, 100000),
                        Arguments.of(POINT_1, Double.POSITIVE_INFINITY)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartPointsAndDistancesShouldMatchAllLocations")
            void testShouldMatchAllLocations(Coordinate start, double distKms) {
                testIsSortedCorrectly(route.getLocationsWithinLengthFromPoint(start, distKms));
            }

            private Stream<Arguments> provideNonOriginLocations() {
                return Stream.of(
                        Arguments.of(LOC_PAST_START),
                        Arguments.of(LOC_PAST_END),
                        Arguments.of(LOC_MIDPOINT)
                );
            }
            @ParameterizedTest
            @MethodSource("provideNonOriginLocations")
            void testZeroDistanceMatchesLocationWhenStartingFromSamePoint(Location loc) {
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(loc.point, 0);
                assertEquals(1, result.size());
                assertEquals(loc.id, result.get(0).id);
            }

            private Stream<Arguments> providePointsForOrigin() {
                return Stream.of(
                        Arguments.of(ORIGIN),
                        Arguments.of(ORIGIN_REFLECTED),
                        Arguments.of(NEAREST_LINE_POINT_TO_ORIGIN),
                        Arguments.of(new Coordinate(ORIGIN_REFLECTED.x * 2, ORIGIN_REFLECTED.y * 2))
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsForOrigin")
            void testZeroDistanceMatchesBothOriginPoints(Coordinate startPoint) {
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(startPoint, 0);
                assertEquals(2, result.size(), result.toString());
                assertEquals(LOC_ORIGIN_ID, result.get(0).id, result.toString());
                assertEquals(LOC_ORIGIN_REFLECTED_ID, result.get(1).id, result.toString());
            }

            private Stream<Arguments> provideMiddleLocations() {
                return Stream.of(
                        Arguments.of(LOC_ORIGIN),
                        Arguments.of(LOC_MIDPOINT),
                        Arguments.of(LOC_ORIGIN_REFLECTED)
                );
            }
            @ParameterizedTest
            @MethodSource("provideMiddleLocations")
            void testZeroDistanceMatchesNothingWhenJustNextToLocation(Location loc) {
                Coordinate p = new Coordinate(loc.point.x + 0.001, loc.point.y - 0.001);
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(p, 0);
                assertEquals(0, result.size());
            }

            @Test
            void testZeroDistanceMatchesNothingOnLinePoint() {
                assertTrue(
                        route.getLocationsWithinLengthFromPoint(LINE_CLOSE_TO_POINT_1, 0).isEmpty()
                );
            }

            @Test
            void testZeroDistanceMatchesLocationPastStartOnStartPoint() {
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(POINT_1, 0);
                assertEquals(1, result.size());
                assertEquals(LOC_PAST_START_ID,  result.get(0).id);
            }

            @Test
            void testZeroDistanceMatchesLocationPastEndOnEndPoint() {
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(POINT_2, 0);
                assertEquals(1, result.size());
                assertEquals(LOC_PAST_END_ID,  result.get(0).id);
            }

            @Test
            void testZeroDistanceMatchesOriginLocationOnNearestToOrigin() {
                List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(
                        NEAREST_LINE_POINT_TO_ORIGIN,
                        0
                );
                assertEquals(2, result.size());
                assertEquals(
                        Stream.of(LOC_ORIGIN_ID, LOC_ORIGIN_REFLECTED_ID)
                                .sorted()
                                .collect(Collectors.toList()),
                        result
                                .stream()
                                .map(l -> l.id)
                                .sorted()
                                .collect(Collectors.toList())
                );
            }

            private Stream<Arguments> providePointsAndNegativeLengths() {
                return Stream.of(
                        Arguments.of(MIDPOINT, -1),
                        Arguments.of(MIDPOINT, -0.00001),
                        Arguments.of(MIDPOINT, Double.NEGATIVE_INFINITY),
                        Arguments.of(ORIGIN, -18.321),
                        Arguments.of(ORIGIN, Double.NEGATIVE_INFINITY)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsAndNegativeLengths")
            void testAlwaysThrowsForNegativeDistance(Coordinate point, double distKms) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getLocationsWithinLengthFromPoint(point, distKms)
                );
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetLocationsAfterPoint {

            private Stream<Arguments> providePointsShouldMatchAllLocations() {
                return Stream.of(
                        Arguments.of(JUST_PAST_POINT_1),
                        Arguments.of(PAST_POINT_1),
                        Arguments.of(POINT_1)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsShouldMatchAllLocations")
            void testShouldMatchAllLocations(Coordinate point) {
                List<LocationAlongPath> result = route.getLocationsAfterPoint(point);
                assertEquals(5, result.size());
                testIsSortedCorrectly(result);
            }

            private Stream<Arguments> providePointsShouldMatchAllExceptFirstPoint() {
                return Stream.of(
                        Arguments.of(LINE_CLOSE_TO_POINT_1),
                        Arguments.of(LINE_VERY_CLOSE_TO_POINT_1),
                        Arguments.of(NEAREST_LINE_POINT_TO_ORIGIN),
                        Arguments.of(ORIGIN_REFLECTED),
                        Arguments.of(ORIGIN)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsShouldMatchAllExceptFirstPoint")
            void testShouldMatchAllExceptFirstPoint(Coordinate point) {
                List<LocationAlongPath> result = route.getLocationsAfterPoint(point);
                assertEquals(4, result.size());
                assertEquals(
                        Stream.of(LOC_ORIGIN_ID, LOC_ORIGIN_REFLECTED_ID).sorted().collect(Collectors.toList()),
                        Stream.of(result.get(0), result.get(1)).map(l -> l.id).sorted().collect(Collectors.toList())
                );
                assertEquals(LOC_MIDPOINT_ID, result.get(2).id);
                assertEquals(LOC_PAST_END_ID, result.get(3).id);
            }

            private Stream<Arguments> providePointsShouldOnlyMatchLastLocation() {
                return Stream.of(
                        Arguments.of(LINE_CLOSE_TO_POINT_2),
                        Arguments.of(PAST_POINT_2),
                        Arguments.of(POINT_2),
                        Arguments.of(X_INTERCEPT)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsShouldOnlyMatchLastLocation")
            void testShouldOnlyMatchLastLocation(Coordinate start) {
                List<LocationAlongPath> result = route.getLocationsAfterPoint(start);
                assertEquals(1, result.size());
                assertEquals(LOC_PAST_END_ID, result.get(0).id);
            }
        }
    }
}