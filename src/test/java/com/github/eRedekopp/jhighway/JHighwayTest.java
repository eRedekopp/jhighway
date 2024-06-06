package com.github.eRedekopp.jhighway;

import com.opencsv.exceptions.CsvValidationException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.locationtech.jts.geom.Coordinate;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class JHighwayTest {

    public static final String COMPILED_OSM_PATH = "/home/eric/gh-cache";

    public static final String LOCATIONS_CSV_PATH = "/home/eric/Models/Trucker/allstays-and-restareas.csv";

    private static final String OSM_FILE_PATH = "/home/eric/us-latest-highways.osm.pbf";

    private static JHighway jHighway;

    @BeforeAll
    static void beforeAll() throws CsvValidationException, IOException {
        JHighwayTest.jHighway = new JHighway(
                OSM_FILE_PATH,
                COMPILED_OSM_PATH,
                LOCATIONS_CSV_PATH,
                false
        );
    }

    private boolean includesPoint(double lat, double lon, RoutePlanningData route, double marginKms) {
        Coordinate snap = route.getPointAtOffsetFrom(lat, lon, 0);
        double kmsBetween = GeoUtils.haversineLengthKms(new Coordinate[]{snap, new Coordinate(lon, lat)});
        return kmsBetween <= marginKms;
    }

    @Test
    void testTwoPointsAlongAStraightHighway() {
        // Manually checked on Google Maps
        double lat1 = 48.549676, lon1 = -103.624414, lat2 = 48.391021, lon2 = -103.624242;
        double expectedDistanceKms = 17.7028; // 11.0 miles according to Google Maps
        double degDelta = 0.001;
        RoutePlanningData result = jHighway.planRoute(lat1, lon1, lat2, lon2, 10);
        assertInstanceOf(PathRoutePlanningData.class, result);

        assertEquals(expectedDistanceKms, result.getTotalDistanceKms(), 0.01 * expectedDistanceKms);
        // I loaded all the path points into Google My Maps and it was correct. It isn't simply 2 points because
        // the highway has some small bends in it that are all accounted for in the route. Make sure that the
        // route stays the same length and that a random sample from the middle is correct.
        assertEquals(35, result.getPathPoints().size(), result.getPathPoints().toString());
        assertEquals(new Coordinate(-103.6245274, 48.5167428), result.getPathPoints().get(16));

        // Make sure that the start and end points are correct
        assertEquals(lat1, result.getPathPoints().get(0).y, degDelta);
        assertEquals(lon1, result.getPathPoints().get(0).x, degDelta);
        assertEquals(lat1, result.getStartPoint().y, degDelta);
        assertEquals(lon1, result.getStartPoint().x, degDelta);
        assertEquals(lat2, result.getPathPoints().get(result.getPathPoints().size() - 1).y, degDelta);
        assertEquals(lon2, result.getPathPoints().get(result.getPathPoints().size() - 1).x, degDelta);
        assertEquals(lat2, result.getEndPoint().y, degDelta);
        assertEquals(lon2, result.getEndPoint().x, degDelta);

        // There is one truck stop near this stretch of highway. Specifically number 3813 in the dataset
        assertEquals(1, result.getLocationsSortedByDistance().size());
        assertEquals(3813, result.getLocationsSortedByDistance().get(0).id);
    }

    @Nested
    class TestCrossCountryRoadTrip {
        // Phoenix AZ to Pittsburgh PA via I40, I44, I70, I79
        double lat1 = 33.464521, lon1 = -112.107510, lat2 = 40.439886, lon2 = -80.009407;
        double latI40AfterAlbuquerque = 35.000365, lonI40AfterAlbuquerque = -105.824502;
        double latI40BeforeOKCity = 35.520663, lonI40BeforeOKCity = -98.425210;
        double latI44NearTulsa = 36.311976, lonI44NearTulsa = -95.559152;
        double latI44InStLouis = 38.620791, lonI44InStLouis = -90.274728;
        double latI70EastOfStLouis = 38.759068, lonI70EastOfStLouis = -89.833902;
        double latI70BeforePittsburgh = 40.132738, lonI70BeforePittsburgh = -80.323167;
        double latI79BeforePittsburgh = 40.308621, lonI79BeforePittsburgh = -80.155290;
        double expectedDistanceKm = 3370; // According to Google Maps

        RoutePlanningData result;

        @BeforeEach
        void beforeEach() {
            result = jHighway.planRoute(lat1, lon1, lat2, lon2, 1);
        }

        @Test
        void testHasCorrectDistance() {
            assertEquals(expectedDistanceKm, result.getTotalDistanceKms(), 0.01 * expectedDistanceKm);
        }

        @Test
        void testCrossesExpectedWaypoints() {
            assertTrue(includesPoint(latI40AfterAlbuquerque, lonI40AfterAlbuquerque, result, 1));
            assertTrue(includesPoint(latI40BeforeOKCity, lonI40BeforeOKCity, result, 1));
            assertTrue(includesPoint(latI44NearTulsa, lonI44NearTulsa, result, 1));
            assertTrue(includesPoint(latI44InStLouis, lonI44InStLouis, result, 1));
            assertTrue(includesPoint(latI70EastOfStLouis, lonI70EastOfStLouis, result, 1));
            assertTrue(includesPoint(latI70BeforePittsburgh, lonI70BeforePittsburgh, result, 1));
            assertTrue(includesPoint(latI79BeforePittsburgh, lonI79BeforePittsburgh, result, 1));
        }

        @Test
        void testHasExpectedTruckStops() {
            // For my own sanity, only checking the stretch of I40 between Albuquerque and Amarillo
            double albuquerqueLat = 35.053807, albuquerqueLon = -106.843694;
            double distanceToAmarilloKms = 466.71;
            List<Integer> expectedTruckStopIdsInOrder = List.of( // Done manually (snore...)
                    4007, 4005, 4006, 4008, 4056, 4055, 4054, 7460, 7811, 4019, 4027, 7459, 7810, 4064, 4065,
                    4063, 7809, 7458, 4070, 4071, 4072, 4061, 4060, 4033, 4011, 7808, 6109, 6108, 5581
            );

            List<LocationAlongPath> locationsInOrder = result.getLocationsWithinLengthFromPoint(
                    albuquerqueLat,
                    albuquerqueLon,
                    distanceToAmarilloKms
            );
            List<Integer> actualIdsInOrder = locationsInOrder.stream().map(l -> l.id).collect(Collectors.toList());
            assertEquals(expectedTruckStopIdsInOrder, actualIdsInOrder);
        }
    }

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @Nested
    class TestPointRoutes {

        final Coordinate LOUISVILLE_KY = new Coordinate(-85.759351, 38.24472);
        final Coordinate MIDDLE_OF_SOME_FIELD = new Coordinate(-106.250231, 45.052354);
        final Coordinate MIDDLE_OF_NOWHERE = new Coordinate(-103.708946, 44.902357);
        final Coordinate BOWLING_GREEN_SHELL = new Coordinate(-86.39245, 37.009818);

        private Stream<Arguments> provideLocationsMarginsAndExpectedIdsOfTruckStops() {
            // I checked these all manually using Google My Maps and they seem to be correct as far as I can tell.
            Stream<Arguments> louisville = Stream.of(
                    Arguments.of(0, new int[0]),
                    Arguments.of(5, new int[]{2424}),
                    Arguments.of(10, new int[]{2424, 2422, 2423})
            ).map(a -> Arguments.of(LOUISVILLE_KY, "Louisville KY", a.get()[0], a.get()[1]));

            Stream<Arguments> middleOfNowhere = Stream.of(
                    Arguments.of(0, new int[0]),
                    Arguments.of(5, new int[0]),
                    Arguments.of(20, new int[0]),
                    Arguments.of(100, new int[]{
                            5243, 5244, 5242, 7669, 5288, 8165, 5276, 8185, 6729, 5279, 5280, 5248, 5258
                    })
            ).map(a -> Arguments.of(MIDDLE_OF_NOWHERE, "Middle Of Nowhere", a.get()[0], a.get()[1]));

            Stream<Arguments> bowlingGreenShell = Stream.of(
                    Arguments.of(0, new int[0]),
                    Arguments.of(0.08, new int[]{2334}),
                    Arguments.of(0.2, new int[]{2334, 2333}),
                    Arguments.of(1, new int[]{2334, 2333}),
                    Arguments.of(10, new int[]{2334, 2333}),
                    Arguments.of(20, new int[]{2334, 2333, 2332, 2331, 2490, 2491})
            ).map(a -> Arguments.of(
                    BOWLING_GREEN_SHELL,
                    "Bowling Green Shell Station",
                    a.get()[0],
                    a.get()[1])
            );

            Stream<Arguments> someField = Stream.of(
                    Arguments.of(0, new int[0]),
                    Arguments.of(10, new int[0]),
                    Arguments.of(50, new int[0]),
                    Arguments.of(60, new int[]{8167, 6727, 6726})
            ).map(a -> Arguments.of(MIDDLE_OF_SOME_FIELD, "Some Field", a.get()[0], a.get()[1]));

            return Stream.concat(
                    Stream.concat(
                            louisville,
                            someField
                    ),
                    Stream.concat(
                            middleOfNowhere,
                            bowlingGreenShell
                    )
            );
        }
        @ParameterizedTest
        @MethodSource("provideLocationsMarginsAndExpectedIdsOfTruckStops")
        void testLocationsAndMargins(Coordinate location, String locName, double marginKms, int[] expectedIdsSortedByDistance) {
            RoutePlanningData route = jHighway.planRoute(location, location, marginKms);
            assertInstanceOf(PointRoutePlanningData.class, route);
            List<LocationAlongPath> result = route.getLocationsSortedByDistance();
            String msg = locName + ": " + result.stream().map(l -> l.id).collect(Collectors.toList());
            assertArrayEquals(
                    expectedIdsSortedByDistance,
                    result.stream().mapToInt(l -> l.id).toArray(),
                    msg
            );
        }
    }

    @Nested
    class TestSnapToRoad {

        @Test
        void testPointOnRoadAndRightNextToRoad() {
            double latOnRoad = 44.21092, lonOnRoad = -106.00205, latOffRoad = 44.198945, lonOffRoad = -106.011198;
            double expectedDistanceKms = GeoUtils.haversineLengthKms(new Coordinate[]{
                    new Coordinate(lonOnRoad, latOnRoad),
                    new Coordinate(lonOffRoad, latOffRoad)
            });
            RoutePlanningData result = jHighway.planRoute(latOffRoad, lonOffRoad, latOnRoad, lonOnRoad,1);
            assertEquals(expectedDistanceKms, result.getTotalDistanceKms(), 0.05 * expectedDistanceKms);
            assertEquals(3, result.getPathPoints().size());
        }

        @Test
        void testStartPointNotOnRoad() {
            // Drive north on I135, take the clover leaf west down I70 near Trenton KS
            double lat1 = 38.856836, lon1 = -97.643003, lat2 = 38.878100, lon2 = -97.719790;
            double latBeforeTurn = 38.868922, lonBeforeTurn = -97.645180;
            double latAfterTurn = 38.878077, lonAfterTurn = -97.682430;
            double expectedDistanceKms = 8.85139 + 0.21849; // According to Google Maps

            RoutePlanningData result = jHighway.planRoute(lat1, lon1, lat2, lon2, 1);
            assertEquals(expectedDistanceKms, result.getTotalDistanceKms(), 0.01 * expectedDistanceKms);
            assertTrue(includesPoint(latBeforeTurn, lonBeforeTurn, result, 0.05));
            assertTrue(includesPoint(latAfterTurn, lonAfterTurn, result, 0.05));
        }

        @Test
        void testEndPointNotOnRoad() {
            // Start on highway, take 1 turn, then drive into some field
            double lat1 = 41.547180, lon1 = -105.678686, lat2 = 41.561535, lon2 = -105.673032;
            double latAfterTurn = 41.557835, lonAfterTurn = -105.673385;
            double expectedDistanceKms = 0.60877 + 1.23 + 0.28; // According to Google Maps
            RoutePlanningData result = jHighway.planRoute(lat1, lon1, lat2, lon2, 1);

            assertEquals(expectedDistanceKms, result.getTotalDistanceKms(), 0.01 * expectedDistanceKms);
            assertTrue(includesPoint(latAfterTurn, lonAfterTurn, result, 0.05));
        }

        @Test
        void testNeitherPointOnRoad() {
            // Start off the road near Anderson Mountain UT, take the I15 North, turn East onto the I70 then
            // get off the road south into the woods.
            double lat1 = 38.089382, lon1 = -112.626864, lat2 = 38.590577, lon2 = -112.503354;
            double latBeforeTurn = 38.183436, lonBeforeTurn = -112.634128;
            double latAfterTurn = 38.607340, lonAfterTurn = -112.519497;
            double expectedDistanceKms = 2.0 + 67.43151 + 0.25319; // According to Google Maps
            RoutePlanningData result = jHighway.planRoute(lat1, lon1, lat2, lon2, 10);
            assertEquals(expectedDistanceKms, result.getTotalDistanceKms(), 0.01 * expectedDistanceKms);
            assertTrue(includesPoint(latBeforeTurn, lonBeforeTurn, result, 0.05));
            assertTrue(includesPoint(latAfterTurn, lonAfterTurn, result, 0.05));
        }
    }

    @Nested
    class TestConstructor {

        @Nested
        class TestBadFileArguments {
            @Test
            void testThrowsIOExceptionForEmptyOSMFileName() {
                assertThrows(
                        IOException.class,
                        () -> new JHighway(
                                "",
                                COMPILED_OSM_PATH,
                                LOCATIONS_CSV_PATH,
                                false
                        )
                );
            }

            @Test
            void testThrowsIOExceptionForEmptyCompiledOSMDirAndNonExistentOSMFile() {
                String dirname = "/tmp/testdir-" + System.currentTimeMillis();
                new File(dirname).mkdirs();
                assertThrows(
                        IOException.class,
                        () -> new JHighway(
                                "/does/not/exist",
                                dirname,
                                LOCATIONS_CSV_PATH,
                                false
                        )
                );
            }

            @Test
            void testThrowsIOExceptionForEmptyCompiledOSMDirAndEmptyOSMFile() throws IOException {
                String dirname = "/tmp/testdir-" + System.currentTimeMillis();
                String filename = "/tmp/testfile-" + System.currentTimeMillis();
                new File(dirname).mkdirs();
                new File(filename).createNewFile();
                assertThrows(
                        IOException.class,
                        () -> new JHighway(
                                "/does/not/exist",
                                dirname,
                                LOCATIONS_CSV_PATH,
                                false
                        )
                );
            }

            @Test
            void testThrowsIOExceptionForEmptyCompiledOSMDirAndCorruptedOSMFile() throws IOException {
                String dirname = "/tmp/testdir-" + System.currentTimeMillis();
                new File(dirname).mkdirs();
                String filename = "/tmp/testfile-" + System.currentTimeMillis();
                File file = new File(filename);
                file.createNewFile();
                Random rand = new Random();
                try (FileWriter writer = new FileWriter(file)) { // Write garbage to file
                    for (int i = 0; i < 100000; i++) writer.write(rand.nextInt());
                }

                assertThrows(
                        IOException.class,
                        () -> new JHighway(
                                filename,
                                dirname,
                                LOCATIONS_CSV_PATH,
                                false
                        )
                );
            }

            @Test
            void testThrowsIOExceptionForEmptyOSMPath() {
                assertThrows(
                        IOException.class,
                        () -> new JHighway(
                                OSM_FILE_PATH,
                                "/does/not/exist",
                                LOCATIONS_CSV_PATH,
                                false
                        )
                );
            }

            @Test
            void testThrowsIOExceptionForEmptyCSVPath() {
                assertThrows(
                        IOException.class,
                        () -> new JHighway(
                                OSM_FILE_PATH,
                                COMPILED_OSM_PATH,
                                "/does/not/exist",
                                false
                        )
                );
            }
        }

    }
}