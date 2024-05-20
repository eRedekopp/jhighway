package com.github.eRedekopp.jhighway;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.locationtech.jts.geom.Coordinate;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class GeoUtilsTest {

    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    @Nested
    class TestHaversineLength {

        private Stream<Arguments> provideTwoCoordinatesAndExpectedHaversineDistance() {
            return Stream.of(
                    Arguments.of(
                            new Coordinate(120, -14),
                            new Coordinate(120, -14),
                            0
                    ),
                    Arguments.of(
                            new Coordinate(0, 0),
                            new Coordinate(180, 0),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 2
                    ),
                    Arguments.of(
                            new Coordinate(0, 0),
                            new Coordinate(-180, 0),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 2
                    ),
                    Arguments.of(
                            new Coordinate(0, 0),
                            new Coordinate(90, 0),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 4
                    ),
                    Arguments.of(
                            new Coordinate(0, 0),
                            new Coordinate(-90, 0),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 4
                    ),
                    Arguments.of(
                            new Coordinate(0, 0),
                            new Coordinate(360 / 3.14, 0),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 3.14
                    ),
                    Arguments.of(
                            new Coordinate(10, -90),
                            new Coordinate(-20, 90),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 2
                    ),
                    Arguments.of(
                            new Coordinate(120, 0),
                            new Coordinate(0, 90),
                            GeoUtils.EARTH_CIRCUMFERENCE_KMS / 4
                    ),
                    Arguments.of(
                            new Coordinate(-77.0366, 38.8976),
                            new Coordinate(-25.1503, -39.9496),
                            10203.3 // Random points calculated w calculator.net
                    ),
                    Arguments.of(
                            new Coordinate(-20, 20.01),
                            new Coordinate(-19.95, 20),
                            5.35 // Random points calculated w calculator.net
                    )
            );
        }
        @ParameterizedTest
        @MethodSource("provideTwoCoordinatesAndExpectedHaversineDistance")
        void testSimpleLineSegment(Coordinate c1, Coordinate c2, double distKms) {
            double delta = distKms * 0.005;
            assertEquals(distKms, GeoUtils.haversineLengthKms(new Coordinate[]{c1, c2}), delta);
            assertEquals(distKms, GeoUtils.haversineLengthKms(new Coordinate[]{c2, c1}), delta);
        }

        @Test
        void testReturnsZeroForArrayOfSizeOne() {
            assertEquals(
                    0,
                    GeoUtils.haversineLengthKms(new Coordinate[]{new Coordinate(10, -120)})
            );
        }

        @Test
        void testThrowsForEmptyArray() {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> GeoUtils.haversineLengthKms(new Coordinate[]{})
            );
        }
    }

}
