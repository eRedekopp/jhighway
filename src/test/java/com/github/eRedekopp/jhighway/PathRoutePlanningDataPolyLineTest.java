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

public class PathRoutePlanningDataPolyLineTest {

    private static final Coordinate POINT_1 = new Coordinate(-5, 5);
    private static final Coordinate POINT_2 = new Coordinate(0, 5);
    private static final Coordinate POINT_3 = new Coordinate(1, 1);
    private static final Coordinate POINT_4 = new Coordinate(3, -1);
    private static final Coordinate POINT_5 = new Coordinate(-5, -5);
    private static final Coordinate ANOTHER_POINT = new Coordinate(0, 3);
    private static final Coordinate LINE_NEAREST_ANOTHER_POINT =
            new Coordinate(0.47058823529411764, 3.1176470588235294);
    private static final Coordinate PAST_POINT_1 = new Coordinate(-6, 6);
    private static final Coordinate LINE_AFTER_POINT_1 = new Coordinate(-4.9, 5);
    private static final Coordinate PAST_POINT_2 = new Coordinate(0.01, 5.01);
    private static final Coordinate LINE_BEFORE_POINT_2 = new Coordinate(-0.0001, 5);
    private static final Coordinate PAST_POINT_3 = new Coordinate(0, 0);
    private static final Coordinate LINE_AFTER_POINT_4 = new Coordinate(2, -1.5);
    private static final Coordinate PAST_POINT_4 = new Coordinate(4, -1);
    private static final Coordinate LINE_BEFORE_POINT_5 = new Coordinate(-4.9, -4.95);
    private static final Coordinate PAST_POINT_5 = new Coordinate(-5, -5.1234);

    private static final Coordinate[] POINTS = new Coordinate[]{POINT_1, POINT_2, POINT_3, POINT_4, POINT_5};
    private static final Coordinate[] POINTS_REVERSED = new Coordinate[]{POINT_5, POINT_4, POINT_3, POINT_2, POINT_1};

    private static final double SEGMENT_12_LENGTH_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{POINT_1, POINT_2});
    private static final double SEGMENT_23_LENGTH_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{POINT_2, POINT_3});
    private static final double SEGMENT_34_LENGTH_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{POINT_3, POINT_4});
    private static final double SEGMENT_45_LENGTH_KMS = GeoUtils.haversineLengthKms(new Coordinate[]{POINT_4, POINT_5});
    private static final double TOTAL_LENGTH_KMS = GeoUtils.haversineLengthKms(POINTS);

    private static final int LOCATION_TYPE = 3;
    private static final Location LOC_BEFORE_PATH = new Location(0, LOCATION_TYPE, PAST_POINT_1);
    private static final Location LOC_POINT_2 = new Location(1, LOCATION_TYPE, POINT_2);
    private static final Location LOC_ANOTHER_POINT = new Location(2, LOCATION_TYPE, ANOTHER_POINT);
    private static final Location LOC_AFTER_POINT_4 = new Location(3, LOCATION_TYPE, LINE_AFTER_POINT_4);
    private static final Location LOC_AFTER_PATH = new Location(4, LOCATION_TYPE, PAST_POINT_5);
    private static final Location[] LOCATIONS_IN_ORDER = new Location[]{
            LOC_BEFORE_PATH,
            LOC_POINT_2,
            LOC_ANOTHER_POINT,
            LOC_AFTER_POINT_4,
            LOC_AFTER_PATH
    };
    private static final Location[] LOCATIONS_SHUFFLED = new Location[]{
            LOC_AFTER_POINT_4,
            LOC_POINT_2,
            LOC_BEFORE_PATH,
            LOC_AFTER_PATH,
            LOC_ANOTHER_POINT
    };

    private static final int[] LOC_IDS_IN_ORDER = Arrays.stream(LOCATIONS_IN_ORDER)
            .mapToInt(l -> l.id)
            .toArray();

    // This is the best I could get it to perform. TODO look into improvements
    private static final double DEG_DELTA = 0.02;

    private static final double KMS_PCT_DELTA = 0.005;

    private RoutePlanningData route;

    @BeforeEach
    void beforeEach() {
        this.route = new PathRoutePlanningData(
                Arrays.asList(LOCATIONS_SHUFFLED),
                POINTS,
                TOTAL_LENGTH_KMS * 1000
        );
    }

    @Nested
    class TestPoints {
        @Test
        void testHasCorrectStartPoint() {
            assertEquals(POINT_1, route.getStartPoint());
        }

        @Test
        void testHasCorrectEndPoint() {
            assertEquals(POINT_5, route.getEndPoint());
        }

        @Test
        void testHasCorrectPoints() {
            assertArrayEquals(
                    POINTS,
                    route.getPathPoints().toArray(Coordinate[]::new)
            );
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPathPointsBetween {

            private Stream<Arguments> provideStartAndEndPointsShouldMatchAllPoints() {
                return Stream.of(
                        Arguments.of(POINT_1, POINT_5),
                        Arguments.of(PAST_POINT_1, POINT_5),
                        Arguments.of(POINT_1, PAST_POINT_5),
                        Arguments.of(PAST_POINT_1, PAST_POINT_5)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldMatchAllPoints")
            void testShouldMatchAllPoints(Coordinate start, Coordinate end) {
                assertArrayEquals(POINTS, route.getPathPointsBetween(start, end));
                assertArrayEquals(POINTS_REVERSED, route.getPathPointsBetween(end, start));
            }

            private Stream<Arguments> provideStartAndEndPointsShouldMatchOnlyLastPoint() {
                return Stream.of(
                        Arguments.of(POINT_5, POINT_5),
                        Arguments.of(PAST_POINT_5, POINT_5),
                        Arguments.of(PAST_POINT_5, PAST_POINT_5)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldMatchOnlyLastPoint")
            void testShouldMatchOnlyLastPoint(Coordinate start, Coordinate end) {
                Coordinate[] result = route.getPathPointsBetween(start, end);
                assertArrayEquals(new Coordinate[]{POINT_5, POINT_5}, result);

                result = route.getPathPointsBetween(end, start);
                assertArrayEquals(new Coordinate[]{POINT_5, POINT_5}, result);
            }

            private Stream<Arguments> provideStartAndEndPointsShouldOnlyMatchMiddlePoints() {
                return Stream.of(
                        Arguments.of(POINT_2, POINT_4),
                        Arguments.of(PAST_POINT_2, POINT_4),
                        Arguments.of(POINT_2, PAST_POINT_4),
                        Arguments.of(PAST_POINT_2, PAST_POINT_4)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldOnlyMatchMiddlePoints")
            void testShouldMatchOnlyMiddlePoints(Coordinate start, Coordinate end) {
                Coordinate[] result = route.getPathPointsBetween(start, end);
                assertArrayEquals(new Coordinate[]{POINT_2, POINT_3, POINT_4}, result);

                result = route.getPathPointsBetween(end, start);
                assertArrayEquals(new Coordinate[]{POINT_4, POINT_3, POINT_2}, result);
            }

            private Stream<Arguments> provideStartAndEndPointsShouldOnlyMatchPoint2() {
                return Stream.of(
                        Arguments.of(POINT_2, POINT_2),
                        Arguments.of(PAST_POINT_2, POINT_2)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsShouldOnlyMatchPoint2")
            void testShouldOnlyMatchPoint2(Coordinate start, Coordinate end) {
                Coordinate[] result = route.getPathPointsBetween(start, end);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(POINT_2, result[0], Arrays.toString(result));
                assertEquals(POINT_2, result[1], Arrays.toString(result));

                result = route.getPathPointsBetween(end, start);
                assertEquals(2, result.length, Arrays.toString(result));
                assertEquals(POINT_2, result[0], Arrays.toString(result));
                assertEquals(POINT_2, result[1], Arrays.toString(result));
            }

            private Coordinate[] reversed(Coordinate[] arr) {
                Coordinate[] reversed = new Coordinate[arr.length];
                for (int i = 0; i < arr.length; i++) {
                    reversed[arr.length - 1 - i] = arr[i];
                }
                return reversed;
            }
            private void assertArrayNearlyEquals(Coordinate[] expected, Coordinate[] actual) {
                assertEquals(expected.length, actual.length, Arrays.toString(actual));
                for (int i = 0; i < expected.length; i++) {
                    assertEquals(expected[i].x, actual[i].x, DEG_DELTA);
                    assertEquals(expected[i].y, actual[i].y, DEG_DELTA);
                }
            }
            private Stream<Arguments> provideComputedStartAndEndPointsAndExpectedResult() {
                return Stream.of(
                        Arguments.of(PAST_POINT_1, LINE_AFTER_POINT_1, new Coordinate[]{POINT_1, LINE_AFTER_POINT_1}),
                        Arguments.of(
                                LINE_AFTER_POINT_1,
                                LINE_BEFORE_POINT_5,
                                new Coordinate[]{LINE_AFTER_POINT_1, POINT_2, POINT_3, POINT_4, LINE_BEFORE_POINT_5}
                        ),
                        Arguments.of(
                                LINE_BEFORE_POINT_2,
                                POINT_3,
                                new Coordinate[]{LINE_BEFORE_POINT_2, POINT_2, POINT_3}
                        ),
                        Arguments.of(
                                PAST_POINT_1,
                                ANOTHER_POINT,
                                new Coordinate[]{POINT_1, POINT_2, LINE_NEAREST_ANOTHER_POINT}
                        ),
                        Arguments.of(
                                LINE_AFTER_POINT_1,
                                LINE_BEFORE_POINT_2,
                                new Coordinate[]{LINE_AFTER_POINT_1, LINE_BEFORE_POINT_2}
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("provideComputedStartAndEndPointsAndExpectedResult")
            void testComputedPoints(Coordinate start, Coordinate end, Coordinate[] expected) {
                assertArrayNearlyEquals(expected, route.getPathPointsBetween(start, end));
                assertArrayNearlyEquals(
                        reversed(expected),
                        route.getPathPointsBetween(end, start)
                );
            }

            private Stream<Arguments> provideVariousPointsAndNearestLinePoints() {
                return Stream.concat(
                        Stream.of(
                                Arguments.of(PAST_POINT_1, POINT_1),
                                Arguments.of(PAST_POINT_2, POINT_2),
                                Arguments.of(PAST_POINT_4, POINT_4),
                                Arguments.of(PAST_POINT_5, POINT_5),
                                Arguments.of(ANOTHER_POINT, LINE_NEAREST_ANOTHER_POINT)
                        ),
                        Arrays.stream(POINTS).map(p -> Arguments.of(p, p))
                );
            }
            @ParameterizedTest
            @MethodSource("provideVariousPointsAndNearestLinePoints")
            void testSamePoint(Coordinate arg, Coordinate expected) {
                Coordinate[] result = route.getPathPointsBetween(arg, arg);
                assertEquals(2, result.length);
                assertEquals(expected, result[0]);
                assertEquals(expected, result[1]);
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPathPointsAfter {

            private Stream<Arguments> provideComputedPointsAndExpectedResults() {
                return Stream.of(
                        Arguments.of(
                                LINE_AFTER_POINT_1,
                                new Coordinate[]{LINE_AFTER_POINT_1, POINT_2, POINT_3, POINT_4, POINT_5}
                        ),
                        Arguments.of(
                                LINE_NEAREST_ANOTHER_POINT,
                                new Coordinate[]{LINE_NEAREST_ANOTHER_POINT, POINT_3, POINT_4, POINT_5}
                        ),
                        Arguments.of(
                                LINE_AFTER_POINT_4,
                                new Coordinate[]{LINE_AFTER_POINT_4, POINT_5}
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("provideComputedPointsAndExpectedResults")
            void testComputedPoints(Coordinate point, Coordinate[] expected) {
                assertArrayEquals(expected, route.getPathPointsAfter(point));
            }

            private Stream<Arguments> providePointsOffPathAndExpectedResults() {
                return Stream.of(
                        Arguments.of(PAST_POINT_1, POINTS),
                        Arguments.of(PAST_POINT_4, new Coordinate[]{POINT_4, POINT_5}),
                        Arguments.of(PAST_POINT_2, new Coordinate[]{POINT_2, POINT_3, POINT_4, POINT_5})
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsOffPathAndExpectedResults")
            void testPointsOffPath(Coordinate start, Coordinate[] expected) {
                assertArrayEquals(expected, route.getPathPointsAfter(start));
            }

            private Stream<Arguments> providePointsShouldMatchAllPoints() {
                return Stream.of(POINT_1, PAST_POINT_1).map(Arguments::of);
            }
            @ParameterizedTest
            @MethodSource("providePointsShouldMatchAllPoints")
            void testShouldMatchAllPoints(Coordinate start) {
                assertArrayEquals(POINTS, route.getPathPointsAfter(start));
            }

            private Stream<Arguments> providePointsShouldOnlyMatchLastPoint() {
                return Stream.of(POINT_5, PAST_POINT_5).map(Arguments::of);
            }
            @ParameterizedTest
            @MethodSource("providePointsShouldOnlyMatchLastPoint")
            void testShouldOnlyMatchLastPoint(Coordinate start) {
                assertArrayEquals(new Coordinate[]{POINT_5, POINT_5}, route.getPathPointsAfter(start));
            }

            private Stream<Arguments> providePointsShouldOnlyMatchLastThreePoints() {
                return Stream.of(POINT_3, PAST_POINT_3).map(Arguments::of);
            }
            @ParameterizedTest
            @MethodSource("providePointsShouldOnlyMatchLastThreePoints")
            void testShouldOnlyMatchLastThreePoints(Coordinate start) {
                assertArrayEquals(
                        new Coordinate[]{POINT_3, POINT_4, POINT_5},
                        route.getPathPointsAfter(start)
                );
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPointAtOffsetFrom {

            private Stream<Arguments> providePointsOffLineAndDistancesAndExpectedResults() {
                return Stream.of(
                        Arguments.of(PAST_POINT_1, TOTAL_LENGTH_KMS, POINT_5),
                        Arguments.of(PAST_POINT_2, SEGMENT_23_LENGTH_KMS + SEGMENT_34_LENGTH_KMS, POINT_4),
                        Arguments.of(
                                ANOTHER_POINT,
                                SEGMENT_23_LENGTH_KMS
                                        + SEGMENT_34_LENGTH_KMS
                                        - GeoUtils.haversineLengthKms(
                                                new Coordinate[]{POINT_2, LINE_NEAREST_ANOTHER_POINT}
                                ),
                                POINT_4
                        ),
                        Arguments.of(PAST_POINT_5, 1, POINT_5),
                        Arguments.of(PAST_POINT_5, Double.POSITIVE_INFINITY, POINT_5)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsOffLineAndDistancesAndExpectedResults")
            void testPointsOffLine(Coordinate start, double distKms, Coordinate expected) {
                Coordinate result = route.getPointAtOffsetFrom(start, distKms);
                assertEquals(expected.x, result.x, DEG_DELTA);
                assertEquals(expected.y, result.y, DEG_DELTA);
            }

            private Stream<Arguments> providePointsOnLineAndDistancesAndExpectedResults() {
                return Stream.of(
                        Arguments.of(POINT_1, SEGMENT_12_LENGTH_KMS, POINT_2),
                        Arguments.of(POINT_2, SEGMENT_23_LENGTH_KMS, POINT_3),
                        Arguments.of(POINT_3, SEGMENT_34_LENGTH_KMS, POINT_4),
                        Arguments.of(POINT_4, SEGMENT_45_LENGTH_KMS, POINT_5),
                        Arguments.of(POINT_1, TOTAL_LENGTH_KMS, POINT_5),
                        Arguments.of(POINT_2, SEGMENT_23_LENGTH_KMS + SEGMENT_34_LENGTH_KMS, POINT_4),
                        Arguments.of(
                                LINE_AFTER_POINT_1,
                                SEGMENT_12_LENGTH_KMS
                                        + SEGMENT_23_LENGTH_KMS
                                        - GeoUtils.haversineLengthKms(new Coordinate[]{POINT_1, LINE_AFTER_POINT_1}),
                                POINT_3
                        ),
                        Arguments.of(POINT_5, 1, POINT_5),
                        Arguments.of(POINT_5, Double.POSITIVE_INFINITY, POINT_5)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsOnLineAndDistancesAndExpectedResults")
            void testPointsOnLine(Coordinate start, double distKms, Coordinate expected) {
                Coordinate result = route.getPointAtOffsetFrom(start, distKms);
                assertEquals(expected.x, result.x, DEG_DELTA);
                assertEquals(expected.y, result.y, DEG_DELTA);
            }

            private Stream<Arguments> providePointsOnLine() {
                return Stream.of(
                        POINT_1,
                        POINT_2,
                        POINT_3,
                        POINT_4,
                        POINT_5,
                        LINE_AFTER_POINT_1,
                        LINE_AFTER_POINT_4,
                        LINE_NEAREST_ANOTHER_POINT,
                        LINE_BEFORE_POINT_2,
                        LINE_BEFORE_POINT_5
                ).map(Arguments::of);
            }
            @ParameterizedTest
            @MethodSource("providePointsOnLine")
            void testZeroDistanceOnLineReturnsSamePoint(Coordinate point) {
                Coordinate result = route.getPointAtOffsetFrom(point, 0);
                assertEquals(point.x, result.x, DEG_DELTA);
                assertEquals(point.y, result.y, DEG_DELTA);
            }

            private Stream<Arguments> providePointsOffLineAndNearestLinePoints() {
                return Stream.of(
                        Arguments.of(PAST_POINT_1, POINT_1),
                        Arguments.of(PAST_POINT_2, POINT_2),
                        Arguments.of(PAST_POINT_4, POINT_4),
                        Arguments.of(PAST_POINT_5, POINT_5),
                        Arguments.of(ANOTHER_POINT, LINE_NEAREST_ANOTHER_POINT)
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsOffLineAndNearestLinePoints")
            void testZeroDistanceOffLineReturnsNearestLinePoint(Coordinate arg, Coordinate expected) {
                Coordinate result = route.getPointAtOffsetFrom(arg, 0);
                assertEquals(expected.x, result.x, DEG_DELTA);
                assertEquals(expected.y, result.y, DEG_DELTA);
            }

            @ParameterizedTest
            @ValueSource(doubles = {-0.0001, -1, -12345.678, Double.NEGATIVE_INFINITY})
            void testAlwaysThrowsForNegativeDistance(double distKms) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getPointAtOffsetFrom(POINT_2, distKms)
                );
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getPointAtOffsetFrom(ANOTHER_POINT, distKms)
                );
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetPointAtOffset {

            private Stream<Arguments> provideDistancesAndExpectedResults() {
                return Stream.of(
                        Arguments.of(0, POINT_1),
                        Arguments.of(SEGMENT_12_LENGTH_KMS, POINT_2),
                        Arguments.of(SEGMENT_12_LENGTH_KMS + SEGMENT_23_LENGTH_KMS, POINT_3),
                        Arguments.of(TOTAL_LENGTH_KMS, POINT_5),
                        Arguments.of(SEGMENT_12_LENGTH_KMS / 2, new Coordinate(-2.5, 5)),
                        Arguments.of(
                                SEGMENT_12_LENGTH_KMS + SEGMENT_23_LENGTH_KMS / 2,
                                new Coordinate(0.5, 3)
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("provideDistancesAndExpectedResults")
            void testPositiveDistances(double distKms, Coordinate expected) {
                Coordinate result = route.getPointAtOffset(distKms);
                assertEquals(expected.x, result.x, DEG_DELTA);
                assertEquals(expected.y, result.y, DEG_DELTA);
            }

            @ParameterizedTest
            @ValueSource(doubles = {-0.0001, -1, -12345.678, Double.NEGATIVE_INFINITY})
            void testAlwaysThrowsForNegativeDistance(double distKms) {
                assertThrows(
                        IllegalArgumentException.class,
                        () -> route.getPointAtOffset(distKms)
                );
            }
        }
    }

    @Nested
    class TestDistances {
        @Test
        void testHasCorrectTotalLength() {
            assertEquals(TOTAL_LENGTH_KMS, route.getTotalDistanceKms());
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetKilometersBetween {

            private Stream<Arguments> provideStartAndEndPointsComputedAndExpectedDistance() {
                return Stream.of(
                        Arguments.of(
                                POINT_1,
                                LINE_AFTER_POINT_1,
                                GeoUtils.haversineLengthKms(new Coordinate[]{POINT_1, LINE_AFTER_POINT_1})
                        ),
                        Arguments.of(
                                LINE_AFTER_POINT_1,
                                LINE_BEFORE_POINT_5,
                                TOTAL_LENGTH_KMS
                                        - GeoUtils.haversineLengthKms(new Coordinate[]{POINT_1, LINE_AFTER_POINT_1})
                                        - GeoUtils.haversineLengthKms(new Coordinate[]{LINE_BEFORE_POINT_5, POINT_5})
                        ),
                        Arguments.of(
                                LINE_BEFORE_POINT_2,
                                LINE_NEAREST_ANOTHER_POINT,
                                SEGMENT_12_LENGTH_KMS
                                        + SEGMENT_23_LENGTH_KMS
                                        - GeoUtils.haversineLengthKms(new Coordinate[]{POINT_1, LINE_BEFORE_POINT_2})
                                        - GeoUtils.haversineLengthKms(new Coordinate[]{POINT_3, LINE_NEAREST_ANOTHER_POINT})
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsComputedAndExpectedDistance")
            void testComputedPoints(Coordinate start, Coordinate end, double distKms) {
                double delta = distKms * KMS_PCT_DELTA;
                assertEquals(distKms, route.getKilometersBetween(start, end), delta);
                assertEquals(-1 * distKms, route.getKilometersBetween(end, start), delta);
            }

            private Stream<Arguments> provideStartAndEndPointsOffPathAndExpectedDistances() {
                return Stream.of(
                        Arguments.of(PAST_POINT_1, POINT_2, SEGMENT_12_LENGTH_KMS),
                        Arguments.of(
                                PAST_POINT_3,
                                PAST_POINT_5,
                                SEGMENT_34_LENGTH_KMS + SEGMENT_45_LENGTH_KMS
                        ),
                        Arguments.of(
                                ANOTHER_POINT,
                                POINT_4,
                                SEGMENT_34_LENGTH_KMS + GeoUtils.haversineLengthKms(new Coordinate[]{
                                        LINE_NEAREST_ANOTHER_POINT,
                                        POINT_3
                                })
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPointsOffPathAndExpectedDistances")
            void testPointsOffPath(Coordinate start, Coordinate end, double distKms) {
                double delta = distKms * KMS_PCT_DELTA;
                assertEquals(distKms, route.getKilometersBetween(start, end), delta);
                assertEquals(-1 * distKms, route.getKilometersBetween(end, start), delta);
            }

            private Stream<Arguments> provideStartAndEndPathPointsAndExpectedDistances() {
                return Stream.of(
                        Arguments.of(POINT_1, POINT_5, TOTAL_LENGTH_KMS),
                        Arguments.of(POINT_1, POINT_2, SEGMENT_12_LENGTH_KMS),
                        Arguments.of(POINT_2, POINT_3, SEGMENT_23_LENGTH_KMS),
                        Arguments.of(POINT_3, POINT_4, SEGMENT_34_LENGTH_KMS),
                        Arguments.of(POINT_4, POINT_5, SEGMENT_45_LENGTH_KMS)
                );
            }
            @ParameterizedTest
            @MethodSource("provideStartAndEndPathPointsAndExpectedDistances")
            void testPointsOnPath(Coordinate start, Coordinate end, double distKms) {
                double delta = distKms * KMS_PCT_DELTA;
                assertEquals(distKms, route.getKilometersBetween(start, end), delta);
                assertEquals(-1 * distKms, route.getKilometersBetween(end, start), delta);
            }

            private Stream<Arguments> providePointsOnPath() {
                return Stream.concat(
                        Arrays.stream(POINTS),
                        Stream.of(LINE_AFTER_POINT_1, LINE_AFTER_POINT_4, LINE_NEAREST_ANOTHER_POINT)
                ).map(Arguments::of);
            }
            @ParameterizedTest
            @MethodSource("providePointsOnPath")
            void testPointsOnPathReturnsZeroDistanceForSamePoint(Coordinate p) {
                assertEquals(0, route.getKilometersBetween(p, p));
            }

            private Stream<Arguments> providePointsOffPath() {
                return Stream.of(
                        PAST_POINT_1,
                        PAST_POINT_5,
                        ANOTHER_POINT,
                        new Coordinate(-1000, 12345)
                ).map(Arguments::of);
            }
            @ParameterizedTest
            @MethodSource("providePointsOffPath")
            void testPointsOffPathReturnsZeroDistanceForSamePoint(Coordinate p) {
                assertEquals(0, route.getKilometersBetween(p, p));
            }
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestKmsAndDegrees {
            private Stream<Arguments> provideKmsAndDegrees() {
                double totalLengthDegs = 0;
                for (int i = 1; i < POINTS.length; i++) totalLengthDegs += Math.sqrt(
                        Math.pow(POINTS[i-1].x - POINTS[i].x, 2) + Math.pow(POINTS[i-1].y - POINTS[i].y, 2)
                );

                return Stream.of(
                        Arguments.of(0, 0),
                        Arguments.of(TOTAL_LENGTH_KMS, totalLengthDegs),
                        Arguments.of(TOTAL_LENGTH_KMS / 123.45, totalLengthDegs / 123.45),
                        Arguments.of(
                                SEGMENT_12_LENGTH_KMS,
                                Math.sqrt(Math.pow(POINT_1.x - POINT_2.x, 2) + Math.pow(POINT_1.y - POINT_2.y, 2))
                        ),
                        Arguments.of(
                                SEGMENT_45_LENGTH_KMS,
                                Math.sqrt(Math.pow(POINT_4.x - POINT_5.x, 2) + Math.pow(POINT_4.y - POINT_5.y, 2))
                        )
                );
            }

            @ParameterizedTest
            @MethodSource("provideKmsAndDegrees")
            void testKmsToDegrees(double kms, double degrees) {
                assertEquals(degrees, route.kmsToDegreesAlongPath(kms), DEG_DELTA);
            }

            @ParameterizedTest
            @MethodSource("provideKmsAndDegrees")
            void testDegreesToKms(double kms, double degrees) {
                assertEquals(kms, route.degreesAlongPathToKms(degrees), kms * KMS_PCT_DELTA);
            }
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @Nested
    class TestLocations {

        @Test
        void testHasCorrectNumberOfLocations() {
            assertEquals(5, route.getLocationsSortedByDistance().size());
        }

        @Test
        void testLocationsSortedInCorrectOrder() {
            assertArrayEquals(
                    LOC_IDS_IN_ORDER,
                    route.getLocationsSortedByDistance().stream().mapToInt(l -> l.id).toArray()
            );
        }

        private LocationAlongPath getLocationWithId(int id) {
            return route.getLocationsSortedByDistance().stream().filter(l -> l.id == id).findFirst().orElseThrow();
        }
        private double distDegs(Coordinate p1, Coordinate p2) {
            return Math.sqrt(Math.pow(p1.x - p2.x, 2) + Math.pow(p1.y - p2.y, 2));
        }
        private Stream<Arguments> provideLocationsAndExpectedDistances() {
            return Stream.of(
                    Arguments.of(LOC_BEFORE_PATH, 0),
                    Arguments.of(LOC_POINT_2, distDegs(POINT_1, POINT_2)),
                    Arguments.of(
                            LOC_ANOTHER_POINT,
                            distDegs(POINT_1, POINT_2) + distDegs(POINT_2, LINE_NEAREST_ANOTHER_POINT)
                    ),
                    Arguments.of(
                            LOC_AFTER_POINT_4,
                            distDegs(POINT_1, POINT_2)
                                    + distDegs(POINT_2, POINT_3)
                                    + distDegs(POINT_3, POINT_4)
                                    + distDegs(POINT_4, LINE_AFTER_POINT_4)
                    ),
                    Arguments.of(
                            LOC_AFTER_PATH,
                                    distDegs(POINT_1, POINT_2)
                                            + distDegs(POINT_2, POINT_3)
                                            + distDegs(POINT_3, POINT_4)
                                            + distDegs(POINT_4, POINT_5)
                    )
            );
        }
        @ParameterizedTest
        @MethodSource("provideLocationsAndExpectedDistances")
        void testCreatedLocationsAlongPathCorrectly(Location loc, double distDegs) {
            LocationAlongPath result = getLocationWithId(loc.id);
            assertEquals(LOCATION_TYPE, result.type);
            assertEquals(loc.point, result.point);
            assertEquals(distDegs, result.pathOffset);
        }

        private void testLocationsAfterPoint(List<LocationAlongPath> result, int numLocationsAfter, String msg) {
            assertEquals(numLocationsAfter, result.size(), msg);
            for (int i = 0; i < numLocationsAfter; i++) {
                int idx = LOCATIONS_IN_ORDER.length - numLocationsAfter + i;
                assertEquals(LOCATIONS_IN_ORDER[idx].id, result.get(i).id, msg);
            }
        }

        private Stream<Arguments> providePointsAndNumLocationsAfter() {
            return Stream.of(
                    Arguments.of(POINT_1, 5),
                    Arguments.of(PAST_POINT_1, 5),
                    Arguments.of(LINE_AFTER_POINT_1, 4),
                    Arguments.of(LINE_BEFORE_POINT_2, 4),
                    Arguments.of(POINT_2, 4),
                    Arguments.of(PAST_POINT_2, 4),
                    Arguments.of(ANOTHER_POINT, 3),
                    Arguments.of(LINE_NEAREST_ANOTHER_POINT, 3),
                    Arguments.of(PAST_POINT_3, 2),
                    Arguments.of(POINT_3, 2),
                    Arguments.of(POINT_4, 2),
                    Arguments.of(PAST_POINT_4, 2),
                    Arguments.of(LINE_AFTER_POINT_4, 2),
                    Arguments.of(LINE_BEFORE_POINT_5, 1),
                    Arguments.of(POINT_5, 1),
                    Arguments.of(PAST_POINT_5, 1)
            );
        }
        @ParameterizedTest
        @MethodSource("providePointsAndNumLocationsAfter")
        void testGetLocationsAfterPoint(Coordinate point, int numLocationsAfter) {
            testLocationsAfterPoint(route.getLocationsAfterPoint(point), numLocationsAfter, point.toString());
        }

        @TestInstance(TestInstance.Lifecycle.PER_CLASS)
        @Nested
        class TestGetLocationsWithinLengthFromPoint {

            private Stream<Arguments> providePointsAndNumberOfLocationsImmediatelyNearby() {
                return Stream.of(
                        Arguments.of(LINE_NEAREST_ANOTHER_POINT, 1), // on location
                        Arguments.of(ANOTHER_POINT, 1),
                        Arguments.of(new Coordinate(-3, 4.5), 0), // between 1 and 2
                        Arguments.of(new Coordinate(1.95, -1.4), 1), // next to loc after 4
                        Arguments.of(new Coordinate(0, 0), 0) // origin: not near anything
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsAndNumberOfLocationsImmediatelyNearby")
            void testShortDistance(Coordinate point, int numLocationsClose) {
                assertEquals(
                        numLocationsClose,
                        route.getLocationsWithinLengthFromPoint(point, 5).size()
                );
            }

            private Stream<Arguments> provideTestVeryLongDistances() {
                return providePointsAndNumLocationsAfter();
            }
            @ParameterizedTest
            @MethodSource("provideTestVeryLongDistances")
            void testVeryLongDistances(Coordinate point, int numLocationsAfter) {
                List<Double> distances = List.of(
                        TOTAL_LENGTH_KMS,
                        TOTAL_LENGTH_KMS * 100,
                        Double.POSITIVE_INFINITY
                );
                for (double dist : distances) {
                    List<LocationAlongPath> result = route.getLocationsWithinLengthFromPoint(point, dist);
                    String msg = String.format(
                            "Distance: %s km, locations = %s",
                            dist,
                            result.stream().map(l -> l.id).collect(Collectors.toList())
                    );
                    testLocationsAfterPoint(result, numLocationsAfter, msg);
                }
            }

            private Stream<Arguments> providePointsNotOnLocations() {
                return Stream.of(
                        Arguments.of(PAST_POINT_3),
                        Arguments.of(POINT_3),
                        Arguments.of(POINT_4),
                        Arguments.of(new Coordinate(-3, 5))
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsNotOnLocations")
            void testNoLocationsWithinZeroDistanceWhenNotOnPoint(Coordinate point) {
                assertTrue(route.getLocationsWithinLengthFromPoint(point, 0).isEmpty());
            }

            private Stream<Arguments> providePointsOnLocations() {
                return Stream.concat(
                        Arrays.stream(LOCATIONS_IN_ORDER)
                                .map(l -> Arguments.of(l.point, l.id)),
                        Stream.of(
                                Arguments.of(POINT_1, LOC_BEFORE_PATH.id),
                                Arguments.of(LINE_NEAREST_ANOTHER_POINT, LOC_ANOTHER_POINT.id),
                                Arguments.of(POINT_5, LOC_AFTER_PATH.id)
                        )
                );
            }
            @ParameterizedTest
            @MethodSource("providePointsOnLocations")
            void testReturnsOneLocationWhenZeroDistanceOnPoint(Coordinate point, int locId) {
                List<LocationAlongPath> locations = route.getLocationsWithinLengthFromPoint(point, 0);
                assertEquals(1, locations.size());
                assertEquals(locId, locations.get(0).id);
            }
        }
        
    }
}
