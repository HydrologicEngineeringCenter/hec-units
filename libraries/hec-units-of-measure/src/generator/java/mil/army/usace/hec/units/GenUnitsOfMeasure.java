package mil.army.usace.hec.units;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

import mil.army.usace.hec.units.Loader;
import mil.army.usace.hec.units.Unit;
import tech.units.indriya.unit.UnitDimension;
import mil.army.usace.hec.units.Quantities;


/**
 * TODO: What needs to happen with the units of measure.
 * 
 * 1. Extract out Dimensions, the root level of "what are we measuring"
 * 2. Extract Root dimensions (our abstract parameter include things like "rate of change")
 * 3. Map Quanities from javax.measure.quantity or tech.units.indriya.quantity to our parameters
 *   a. Create additional Quantities as required?
 * 4. For all Units (by system?)
 *   1. Get all "root" units (e.g. meters, feet are "root", "m/s" is a product)*   
 *   2. Get all product units
 *   3. Get all "derived" units
 *   4. Extract the dimension from abstract parameter
 * 
 * 5. For each system
 *   Create instance of each root unit
 *   Create instance of each product unit
 *   Create appropriate composite units
 *   Map unit to System
 * 
 * 6. Create the unit conversions
 *  
 * 
 * 7. Cleanup the packinging and figure out how to even organization all this generation code.
 */
public class GenUnitsOfMeasure {
    public static void main(String[] args) {
        final var outputDir = new File(args[0]);
        final var packageDir = new File(outputDir, "mil/army/usace/hec/units/uom");
        try {
            outputDir.mkdirs();
            packageDir.mkdirs();
            final var loader = new Loader();
            final var parameters = Quantities.load();

            final var dimensions = loader.getDimensions();
            final var units = loader.getUnits();

            generateDimensions(packageDir, dimensions);
            generateUnits(packageDir, units);
            
        } catch (IOException ex) {
            System.err.println("Unable to write unit information.");
            ex.printStackTrace(System.err);
            System.exit(1);
        }
    }


    private static void generateUnits(File outputDir, Map<String, Unit> units) throws IOException {
        try (var writer = new PrintWriter(new File(outputDir, "HecUnits.java"))) {
            writer.println("package mil.army.usace.hec.units.uom;");
            writer.println();
            writer.println("import tech.units.indriya.unit.UnitDimension;");
            writer.println("import tech.units.indriya.unit.BaseUnit;");
            writer.println("import static tech.units.indriya.unit.UnitDimension.*;");
            writer.println("import static mil.army.usace.hec.units.uom.HecDimensions.*;");
            writer.println("import javax.measure.Dimension;");
            writer.println("import javax.measure.quantity.*;");
            writer.println("import javax.measure.Unit;");
            writer.println();

            writer.println("public class HecUnits {");

            for (var unit: units.values()) {
                final String name = unit.getName();
                final String symbol = unit.getAbbreviation();
                if (unit.getSystem().equalsIgnoreCase("NULL") || unit.getSystem().equalsIgnoreCase("SI")) {
                    writer.println(String.format("\tpublic static final Unit<?> %s = new BaseUnit<>(\"%s\", \"%s\", %s);",
                                                 name.toUpperCase().replace(" ", "_").replace("-","_").replace("1000", "Thousand"),
                                                 symbol,
                                                 name,
                                                 dimensionName(unit.getDimension())
                                                ));
                }
            }

            writer.println("}");
            writer.println();
        }
    }


    private static void generateDimensions(File outputDir, List<Dimension> dimensions) throws IOException {
        try (var writer = new PrintWriter(new File(outputDir, "HecDimensions.java"))) {
            writer.println("package mil.army.usace.hec.units.uom;");
            writer.println();
            writer.println("import tech.units.indriya.unit.UnitDimension;");
            writer.println("import javax.measure.Dimension;");
            writer.println();

            writer.println("public class HecDimensions {");
            for (var dimension: dimensions) {
                if (!dimensionInRef(dimension)) {
                    final String name = dimension.name();
                    final String symbol = dimension.symbol();
                    writer.println(String.format("\tpublic static final Dimension %s = UnitDimension.parse('%s');",
                                                    dimensionName(name),
                                                    symbol.length() == 1 ? symbol : "_"));
                    writer.println();
                }
            }

            writer.println("}");
            writer.println("");
        }
    }

    private static String dimensionName(String dimension) {
        return dimension.toUpperCase().replace(" ", "_");
    }

    private static boolean dimensionInRef(Dimension dimension) {
        boolean ret = false;
        Class<UnitDimension> refClass = UnitDimension.class;
        for (var field: refClass.getDeclaredFields()) {
            System.out.println(String.format("%s vs %s, %s", field.getName(), dimensionName(dimension.name()), field.getType().getName()));
            if (field.getType().isAssignableFrom(javax.measure.Dimension.class) &&
                field.getName().equals(dimensionName(dimension.name()))) {
                    System.out.println("Found it");
                    ret = true;
                    break;
            }
        }
        return ret;
    }
}
