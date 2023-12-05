import org.geotools.api.data.FileDataStore;
import org.geotools.api.data.FileDataStoreFinder;
import org.geotools.api.data.SimpleFeatureSource;
import org.geotools.api.feature.simple.SimpleFeature;
import org.geotools.api.feature.simple.SimpleFeatureType;
import org.geotools.api.style.Style;
import org.geotools.feature.DefaultFeatureCollection;
import org.geotools.feature.simple.SimpleFeatureBuilder;
import org.geotools.feature.simple.SimpleFeatureTypeBuilder;
import org.geotools.geometry.jts.JTSFactoryFinder;
import org.geotools.map.FeatureLayer;
import org.geotools.map.Layer;
import org.geotools.map.MapContent;
import org.geotools.referencing.crs.DefaultGeographicCRS;
import org.geotools.styling.SLD;
import org.geotools.swing.JMapFrame;
import org.geotools.swing.data.JFileDataStoreChooser;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.GeometryFactory;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class Display {

    private static Layer makeLocationPoints(List<Location> locations, Color color, int id) {
        return makePoints(
                locations.stream().map(l -> l.point).collect(Collectors.toUnmodifiableList()),
                color,
                id
        );
    }

    private static Layer makePoints(List<Coordinate> points, Color color, int id) {
        SimpleFeatureTypeBuilder ftb = new SimpleFeatureTypeBuilder();
        ftb.setName("point");
        ftb.setCRS(DefaultGeographicCRS.WGS84);
        ftb.add("location", Point.class);
        SimpleFeatureType featureType = ftb.buildFeatureType();
        SimpleFeatureBuilder builder = new SimpleFeatureBuilder(featureType);
        GeometryFactory geometryFactory = JTSFactoryFinder.getGeometryFactory();
        DefaultFeatureCollection featureCollection = new DefaultFeatureCollection("" + id, featureType);
        int i = 0;
        for (Coordinate coord : points) {
            Point point = geometryFactory.createPoint(coord);
            builder.add(point);
            SimpleFeature feature = builder.buildFeature("points" + i++);
            featureCollection.add(feature);
        }
        Style style = SLD.createSimpleStyle(featureType, color);
        return new FeatureLayer(featureCollection, style);
    }

    private static Layer makePath(List<Coordinate> path, Color color) {
        SimpleFeatureTypeBuilder ftb = new SimpleFeatureTypeBuilder();
        ftb.setName("line");
        ftb.setCRS(DefaultGeographicCRS.WGS84);
        ftb.add("location", LineString.class);
        SimpleFeatureType featureType = ftb.buildFeatureType();
        SimpleFeatureBuilder builder = new SimpleFeatureBuilder(featureType);
        GeometryFactory geometryFactory = JTSFactoryFinder.getGeometryFactory();
        LineString lines = geometryFactory.createLineString(path.toArray(Coordinate[]::new));
        builder.add(lines);
        SimpleFeature feature = builder.buildFeature("line");
        DefaultFeatureCollection featureCollection = new DefaultFeatureCollection("internal", featureType);
        featureCollection.add(feature);
        Style style = SLD.createLineStyle(color, 3);
        return new FeatureLayer(featureCollection, style);
    }

    private static Layer makeShapefileLayer() throws IOException {
        File file = new File("/student/err291/ne_50m_admin_0_sovereignty.shp");
        FileDataStore store = FileDataStoreFinder.getDataStore(file);
        SimpleFeatureSource featureSource = store.getFeatureSource();
        Style style = SLD.createSimpleStyle(featureSource.getSchema());
        return new FeatureLayer(featureSource, style);
    }

    public static void showResults(String title, List<Location> locations) throws IOException {
        showResults(title, null, locations);
    }

    public static void showResults(String title, List<Coordinate> path, List<Location> locationsAlongPath) throws IOException {
        MapContent map = new MapContent();
        map.setTitle(title);

        Layer borders = makeShapefileLayer();
        map.addLayer(borders);

        if (path != null && !path.isEmpty()) {
            Layer route = makePath(path, Color.ORANGE);
            map.addLayer(route);
            Layer startAndEnd = makePoints(
                    List.of(path.get(0), path.get(path.size() - 1)),
                    Color.RED,
                    1
            );
            map.addLayer(startAndEnd);
        }

        if (!locationsAlongPath.isEmpty()) {
            Layer locations = makeLocationPoints(locationsAlongPath, Color.GREEN, 0);
            map.addLayer(locations);
        }

        JMapFrame.showMap(map);
    }

}
