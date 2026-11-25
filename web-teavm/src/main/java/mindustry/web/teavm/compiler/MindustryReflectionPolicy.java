package mindustry.web.teavm.compiler;

import org.teavm.extension.Autoregistered;
import org.teavm.extension.introspect.IntrospectClass;
import org.teavm.extension.introspect.IntrospectField;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Field + constructor reflection for current Arc/Mindustry, scoped so TeaVM's dependency
 * analysis stays linear.
 *
 * <p><b>Why scoping matters.</b> At every reflective {@code Field.set(obj, value)} site
 * (Arc {@code Json.readFields}, Mindustry's {@code DataPatcher}), TeaVM's
 * {@code ReflectionDependencyListener.handleFieldSet} connects the type set of
 * {@code value} to <i>every</i> reflectable field. Marking all fields of every
 * {@code arc.*}/{@code mindustry.*} class reflectable (the previous policy) turned that into a
 * (fields x types) product: measured at 400M+ {@code HashMap$Node}s and a 24 GB+ live set
 * inside {@code DependencyAnalyzer.processDependencies}, which is what made the compile appear
 * to "need" 28 GB of heap. It was never inherent to compiling the game.
 *
 * <p>The policy is therefore two-tier:
 * <ol>
 *   <li><b>Value-typed fields everywhere</b> (primitives, primitive arrays, String, boxed
 *   primitives, enums). These carry no or a single fixed type, so they add no type-flow
 *   blow-up. This keeps DataPatcher's numeric/string/enum content patches and simple Json
 *   fields working on any class.</li>
 *   <li><b>Object-typed fields only where Json actually serializes object graphs</b>: game
 *   rules/objectives/markers/spawn groups/sector info ({@code mindustry.game}), save/map
 *   metadata ({@code mindustry.io}, {@code mindustry.maps}), server/admin lists
 *   ({@code mindustry.net}), and a handful of small value types used inside them.</li>
 * </ol>
 * Content classes ({@code Block}, {@code UnitType}, ...) keep value-field reflection only; their
 * object-typed fields are reachable reflectively only through JSON mod/content parsing, which
 * the offline vanilla web milestone does not run.
 *
 * <p>The class predicate is null-safe on purpose: {@code DefaultReflectionSupplier.fillMembers}
 * can hand the policy a {@code null} class when a name in the reflection graph cannot be
 * resolved, and the built-in {@code inPackage} predicate would NPE on it.
 */
@Autoregistered
public final class MindustryReflectionPolicy extends SimpleReflectionPolicy{
    /** Packages whose classes are Json-serialized as object graphs. */
    private static final String[] objectFieldPackages = {
        "mindustry.game.", "mindustry.io.", "mindustry.maps.", "mindustry.net."
    };

    /** Individual value classes outside those packages that appear inside serialized rules/settings. */
    private static final Set<String> objectFieldClasses = Set.of(
        "mindustry.type.ItemStack",
        "mindustry.type.LiquidStack",
        "mindustry.type.PayloadStack",
        "mindustry.type.ItemSeq",
        "mindustry.type.MapLocales",
        "mindustry.type.Weather$WeatherEntry",
        "mindustry.world.meta.Attributes"
    );

    private static final Set<String> valueClasses = Set.of(
        "java.lang.String", "java.lang.Boolean", "java.lang.Byte", "java.lang.Short",
        "java.lang.Character", "java.lang.Integer", "java.lang.Long", "java.lang.Float",
        "java.lang.Double"
    );

    @Override protected void setup(){
        selectClasses(cls -> inPackage(cls, "arc.") || inPackage(cls, "mindustry."))
            .reflectableFields(MindustryReflectionPolicy::reflectableField)
            .reflectableMethods(method -> method.isConstructor());
    }

    private static boolean reflectableField(IntrospectField field){
        if(isValueType(field.type())) return true;
        if(Modifier.isStatic(field.modifiers())) return false;
        IntrospectClass<?> owner = field.declaringClass();
        if(owner == null || owner.name() == null) return false;
        String name = owner.name();
        if(objectFieldClasses.contains(name)) return true;
        for(String pkg : objectFieldPackages){
            if(name.startsWith(pkg)) return true;
        }
        return false;
    }

    private static boolean isValueType(IntrospectClass<?> type){
        if(type == null) return false;
        if(type.isPrimitive() || type.isEnum()) return true;
        if(type.isArray()){
            IntrospectClass<?> component = type.componentType();
            return component != null && component.isPrimitive();
        }
        return type.name() != null && valueClasses.contains(type.name());
    }

    private static boolean inPackage(IntrospectClass<?> cls, String prefix){
        if(cls == null) return false;
        String name = cls.name();
        return name != null && name.startsWith(prefix);
    }
}
