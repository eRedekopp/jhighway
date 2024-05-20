package com.github.eRedekopp.jhighway;

import com.opencsv.exceptions.CsvValidationException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;

import java.io.IOException;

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

    @Nested
    class TestExceptions {

        @Nested
        class TestBadFileArgumentsInConstructor {
            @Test
            void testThrowsIOExceptionForEmptyOSMFileNAme() {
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

            // TODO more low-hanging fruit like this
        }

    }

    @Nested
    class ReplicateBugUvaldeToMountPleasantTX {

        public final Coordinate UVALDE = new Coordinate(
                -99.778173399,
                29.2153494090001
        );

        public final Coordinate MOUNT_PLEASANT = new Coordinate(
                -84.7757616,
                43.5965601990001
        );

        public final Coordinate MISSION = new Coordinate(
                -98.305942,
                26.197461671
        );

        public final Coordinate EDINBURG = new Coordinate(
                -98.1622364729999,
                26.3182819140001
        );

        public final Coordinate SAN_ANTONIO_LOVES_TRUCK_STOP = new Coordinate(
                -98.617826,
                29.31101
        );

        public final Coordinate PFLUGERVILLE_SPEEDY_TRUCK_STOP = new Coordinate(
                -97.664594,
                30.455078
        );

        public static final double MARGIN_KM = 20;

        @Test
        void testPlaceholder() throws CsvValidationException, IOException {

            RoutePlanningData route = jHighway.planRoute(
                    MISSION,
                    EDINBURG,
                    MARGIN_KM
            );

            double dist = route.getKilometersBetween(
                    UVALDE.y, UVALDE.x,
                    29.310792, -98.617865
            );

            fail();
        }

    }

}